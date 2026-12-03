package tn.enicar.soc.grpc_service;

import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.grpc.server.service.GrpcService;
import org.springframework.jdbc.core.JdbcTemplate;

import io.grpc.Status;
import io.grpc.stub.ServerCallStreamObserver;
import io.grpc.stub.StreamObserver;
import tn.enicar.soc.grpc_service.proto.BatchEventAcknowledgement;
import tn.enicar.soc.grpc_service.proto.EventAcknowledgement;
import tn.enicar.soc.grpc_service.proto.EventSubscription;
import tn.enicar.soc.grpc_service.proto.InspectionEvent;
import tn.enicar.soc.grpc_service.proto.InspectionEventsGrpc;

@GrpcService
public class InspectionEventsService extends InspectionEventsGrpc.InspectionEventsImplBase {
	private static final int HISTORY_LIMIT = 1_000;
	private static final Set<String> STATUSES = Set.of(
			"CREATED", "PENDING_SELLER_CONFIRMATION", "PENDING_ASSIGNMENT", "ASSIGNED",
			"ACCEPTED", "SCHEDULED", "IN_PROGRESS", "COMPLETED", "CANCELLED", "REJECTED");

	private final Object lock = new Object();
	private final ArrayDeque<InspectionEvent> history = new ArrayDeque<>();
	private final Set<String> eventIds = new HashSet<>();
	private final List<Subscription> subscribers = new ArrayList<>();
	private final JdbcTemplate jdbc;

	public InspectionEventsService() {
		this.jdbc = null;
	}

	@Autowired
	public InspectionEventsService(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
		loadPersistedHistory();
	}

	private void loadPersistedHistory() {
		if (jdbc == null) return;
		List<InspectionEvent> rows = jdbc.query(
				"""
				SELECT event_id, ticket_id, assignment_id, mechanic_id, garage_id, status, occurred_at
				FROM (SELECT seq_id, event_id, ticket_id, assignment_id, mechanic_id, garage_id, status, occurred_at
				      FROM grpc_inspection_events ORDER BY seq_id DESC LIMIT ?) sub
				ORDER BY seq_id ASC
				""",
				(rs, rowNum) -> InspectionEvent.newBuilder()
						.setEventId(rs.getString("event_id"))
						.setTicketId(rs.getString("ticket_id"))
						.setAssignmentId(rs.getString("assignment_id"))
						.setMechanicId(rs.getString("mechanic_id"))
						.setGarageId(rs.getString("garage_id"))
						.setStatus(rs.getString("status"))
						.setOccurredAt(rs.getString("occurred_at"))
						.build(),
				HISTORY_LIMIT);
		synchronized (lock) {
			for (InspectionEvent event : rows) {
				if (eventIds.add(event.getEventId())) {
					history.addLast(event);
				}
			}
		}
	}

	@Override
	public void publishEvent(InspectionEvent event, StreamObserver<EventAcknowledgement> response) {
		String invalid = validate(event);
		if (invalid != null) {
			response.onError(Status.INVALID_ARGUMENT.withDescription(invalid).asRuntimeException());
			return;
		}
		recordAndBroadcast(event);
		response.onNext(EventAcknowledgement.newBuilder()
				.setEventId(event.getEventId())
				.setAccepted(true)
				.build());
		response.onCompleted();
	}

	@Override
	public StreamObserver<InspectionEvent> publishEventStream(StreamObserver<BatchEventAcknowledgement> response) {
		return new StreamObserver<>() {
			private int acceptedCount = 0;
			private int duplicateCount = 0;
			private final List<String> ids = new ArrayList<>();

			@Override
			public void onNext(InspectionEvent event) {
				String invalid = validate(event);
				if (invalid != null) {
					response.onError(Status.INVALID_ARGUMENT.withDescription(invalid).asRuntimeException());
					return;
				}
				if (recordAndBroadcast(event)) {
					acceptedCount++;
					ids.add(event.getEventId());
				} else {
					duplicateCount++;
				}
			}

			@Override
			public void onError(Throwable t) {
			}

			@Override
			public void onCompleted() {
				response.onNext(BatchEventAcknowledgement.newBuilder()
						.setAcceptedCount(acceptedCount)
						.setDuplicateCount(duplicateCount)
						.addAllEventIds(ids)
						.build());
				response.onCompleted();
			}
		};
	}

	@Override
	public void subscribe(EventSubscription filter, StreamObserver<InspectionEvent> response) {
		Subscription subscription = new Subscription(filter, response);
		if (response instanceof ServerCallStreamObserver<?> serverObserver) {
			serverObserver.setOnCancelHandler(subscription::cancel);
		}
		synchronized (lock) {
			if (subscription.cancelled) return;
			subscribers.add(subscription);
			for (InspectionEvent event : history) {
				if (matches(subscription.filter, event) && !subscription.send(event)) {
					break;
				}
			}
		}
	}

	@Override
	public StreamObserver<EventSubscription> streamEvents(StreamObserver<InspectionEvent> response) {
		Subscription subscription = new Subscription(EventSubscription.getDefaultInstance(), response);
		if (response instanceof ServerCallStreamObserver<?> serverObserver) {
			serverObserver.setOnCancelHandler(subscription::cancel);
		}
		synchronized (lock) {
			subscribers.add(subscription);
		}
		return new StreamObserver<>() {
			@Override
			public void onNext(EventSubscription updatedFilter) {
				synchronized (lock) {
					subscription.filter = updatedFilter;
					for (InspectionEvent event : history) {
						if (matches(updatedFilter, event) && !subscription.send(event)) {
							break;
						}
					}
				}
			}

			@Override
			public void onError(Throwable t) {
				subscription.cancel();
			}

			@Override
			public void onCompleted() {
				subscription.cancel();
				try {
					response.onCompleted();
				} catch (RuntimeException ignored) {
				}
			}
		};
	}

	private boolean recordAndBroadcast(InspectionEvent event) {
		synchronized (lock) {
			if (!eventIds.add(event.getEventId())) {
				return false;
			}
			if (jdbc != null) {
				try {
					jdbc.update("""
							INSERT INTO grpc_inspection_events
							(event_id, ticket_id, assignment_id, mechanic_id, garage_id, status, occurred_at)
							VALUES (?, ?, ?, ?, ?, ?, ?)
							""",
							event.getEventId(), event.getTicketId(), event.getAssignmentId(),
							event.getMechanicId(), event.getGarageId(), event.getStatus(), event.getOccurredAt());
				} catch (DataIntegrityViolationException duplicate) {
					return false;
				}
			}
			history.addLast(event);
			if (history.size() > HISTORY_LIMIT) {
				eventIds.remove(history.removeFirst().getEventId());
			}
			for (Subscription subscriber : List.copyOf(subscribers)) {
				if (matches(subscriber.filter, event)) {
					subscriber.send(event);
				}
			}
			return true;
		}
	}

	private static String validate(InspectionEvent event) {
		if (event.getEventId().isBlank()) return "event_id is required";
		if (event.getTicketId().isBlank()) return "ticket_id is required";
		if (event.getGarageId().isBlank()) return "garage_id is required";
		if (!STATUSES.contains(event.getStatus())) return "status is invalid";
		try {
			OffsetDateTime.parse(event.getOccurredAt());
		} catch (DateTimeParseException | NullPointerException ex) {
			return "occurred_at must be an ISO-8601 timestamp with an offset";
		}
		return null;
	}

	private static boolean matches(EventSubscription filter, InspectionEvent event) {
		return (filter.getTicketId().isBlank() || filter.getTicketId().equals(event.getTicketId()))
				&& (filter.getMechanicId().isBlank() || filter.getMechanicId().equals(event.getMechanicId()))
				&& (filter.getGarageId().isBlank() || filter.getGarageId().equals(event.getGarageId()));
	}

	private final class Subscription {
		private volatile EventSubscription filter;
		private final StreamObserver<InspectionEvent> observer;
		private volatile boolean cancelled;

		private Subscription(EventSubscription filter, StreamObserver<InspectionEvent> observer) {
			this.filter = filter;
			this.observer = observer;
		}

		private boolean send(InspectionEvent event) {
			if (cancelled) return false;
			try {
				observer.onNext(event);
				return true;
			} catch (RuntimeException ex) {
				cancel();
				try {
					observer.onError(Status.INTERNAL.withDescription("Subscriber observer failed").asRuntimeException());
				} catch (RuntimeException ignored) {
				}
				return false;
			}
		}

		private void cancel() {
			cancelled = true;
			synchronized (lock) {
				subscribers.remove(this);
			}
		}
	}
}
