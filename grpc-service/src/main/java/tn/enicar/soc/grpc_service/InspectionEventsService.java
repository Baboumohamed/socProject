package tn.enicar.soc.grpc_service;

import io.grpc.Status;
import io.grpc.stub.ServerCallStreamObserver;
import io.grpc.stub.StreamObserver;
import org.springframework.grpc.server.service.GrpcService;
import tn.enicar.soc.grpc_service.proto.EventAcknowledgement;
import tn.enicar.soc.grpc_service.proto.EventSubscription;
import tn.enicar.soc.grpc_service.proto.InspectionEvent;
import tn.enicar.soc.grpc_service.proto.InspectionEventsGrpc;

import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@GrpcService
public class InspectionEventsService extends InspectionEventsGrpc.InspectionEventsImplBase {
	private static final int HISTORY_LIMIT = 1_000;
	private static final Set<String> STATUSES = Set.of(
			"CREATED", "PENDING_SELLER_CONFIRMATION", "PENDING_ASSIGNMENT", "ASSIGNED",
			"ACCEPTED", "SCHEDULED", "IN_PROGRESS", "COMPLETED", "CANCELLED", "REJECTED");

	private final Object lock = new Object();
	// ponytail: retain/dedupe the latest 1,000 events in memory; use a durable broker for restart-safe delivery.
	private final ArrayDeque<InspectionEvent> history = new ArrayDeque<>();
	private final Set<String> eventIds = new HashSet<>();
	private final List<Subscription> subscribers = new ArrayList<>();

	@Override
	public void publishEvent(InspectionEvent event, StreamObserver<EventAcknowledgement> response) {
		String invalid = validate(event);
		if (invalid != null) {
			response.onError(Status.INVALID_ARGUMENT.withDescription(invalid).asRuntimeException());
			return;
		}

		synchronized (lock) {
			if (eventIds.add(event.getEventId())) {
				history.addLast(event);
				if (history.size() > HISTORY_LIMIT) {
					eventIds.remove(history.removeFirst().getEventId());
				}
				for (Subscription subscriber : List.copyOf(subscribers)) {
					if (matches(subscriber.filter, event)) {
						subscriber.send(event);
					}
				}
			}
		}

		response.onNext(EventAcknowledgement.newBuilder()
				.setEventId(event.getEventId())
				.setAccepted(true)
				.build());
		response.onCompleted();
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
				if (matches(filter, event) && !subscription.send(event)) {
					break;
				}
			}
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
		private final EventSubscription filter;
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
					// The observer is already unusable.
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
