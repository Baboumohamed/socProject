package tn.enicar.soc.grpc_service;

import io.grpc.Status;
import io.grpc.stub.ServerCallStreamObserver;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.Test;
import tn.enicar.soc.grpc_service.proto.BatchEventAcknowledgement;
import tn.enicar.soc.grpc_service.proto.EventAcknowledgement;
import tn.enicar.soc.grpc_service.proto.EventSubscription;
import tn.enicar.soc.grpc_service.proto.InspectionEvent;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InspectionEventsServiceTests {
	private final InspectionEventsService service = new InspectionEventsService();

	@Test
	void publishesAndReplaysEventsMatchingBothFilters() {
		publish(event("one", "ticket-a", "mechanic-a"));
		publish(event("two", "ticket-a", "mechanic-b"));
		publish(event("three", "ticket-b", "mechanic-a"));

		RecordingObserver<InspectionEvent> subscriber = new RecordingObserver<>();
		service.subscribe(EventSubscription.newBuilder()
				.setTicketId("ticket-a")
				.setMechanicId("mechanic-a")
				.build(), subscriber);

		assertEquals(List.of("one"), subscriber.values.stream().map(InspectionEvent::getEventId).toList());
		publish(event("four", "ticket-a", "mechanic-a"));
		assertEquals(List.of("one", "four"), subscriber.values.stream().map(InspectionEvent::getEventId).toList());
	}

	@Test
	void emptyFilterReceivesAllEvents() {
		RecordingObserver<InspectionEvent> subscriber = new RecordingObserver<>();
		service.subscribe(EventSubscription.getDefaultInstance(), subscriber);
		publish(event("one", "ticket-a", "mechanic-a"));
		publish(event("two", "ticket-b", "mechanic-b"));

		assertEquals(2, subscriber.values.size());
	}

	@Test
	void filtersEventsByGarage() {
		publish(event("one", "ticket-a", "mechanic-a", "garage-a"));
		publish(event("two", "ticket-b", "mechanic-a", "garage-b"));
		RecordingObserver<InspectionEvent> subscriber = new RecordingObserver<>();
		service.subscribe(EventSubscription.newBuilder().setGarageId("garage-a").build(), subscriber);

		assertEquals(List.of("one"), subscriber.values.stream().map(InspectionEvent::getEventId).toList());
	}

	@Test
	void duplicateIdIsAcknowledgedWithoutRepublishing() {
		RecordingObserver<InspectionEvent> subscriber = new RecordingObserver<>();
		service.subscribe(EventSubscription.getDefaultInstance(), subscriber);
		InspectionEvent event = event("same", "ticket-a", "mechanic-a");

		assertTrue(publish(event).values.get(0).getAccepted());
		assertTrue(publish(event).values.get(0).getAccepted());
		assertEquals(List.of("same"), subscriber.values.stream().map(InspectionEvent::getEventId).toList());
	}

	@Test
	void invalidRequiredFieldsStatusAndTimestampReturnInvalidArgument() {
		assertInvalid(InspectionEvent.newBuilder().setEventId("id").build(), "ticket_id");
		assertInvalid(InspectionEvent.newBuilder().setEventId("id").setTicketId("ticket").build(), "garage_id");
		assertInvalid(event("status", "ticket", "mechanic").toBuilder().setStatus("UNKNOWN").build(), "status");
		assertInvalid(event("timestamp", "ticket", "mechanic").toBuilder().setOccurredAt("not-a-time").build(),
				"occurred_at");
	}

	@Test
	void brokenSubscriberIsRemovedWithoutRejectingPublish() {
		StreamObserver<InspectionEvent> broken = new StreamObserver<>() {
			@Override public void onNext(InspectionEvent value) { throw new IllegalStateException("closed"); }
			@Override public void onError(Throwable error) { }
			@Override public void onCompleted() { }
		};
		service.subscribe(EventSubscription.getDefaultInstance(), broken);
		assertTrue(publish(event("one", "ticket", "mechanic")).values.get(0).getAccepted());

		RecordingObserver<InspectionEvent> nextSubscriber = new RecordingObserver<>();
		service.subscribe(EventSubscription.getDefaultInstance(), nextSubscriber);
		publish(event("two", "ticket", "mechanic"));
		assertEquals(List.of("one", "two"), nextSubscriber.values.stream().map(InspectionEvent::getEventId).toList());
	}

	@Test
	void cancelledSubscriberStopsReceivingEvents() {
		CancellableObserver subscriber = new CancellableObserver();
		service.subscribe(EventSubscription.getDefaultInstance(), subscriber);
		subscriber.cancel();
		publish(event("one", "ticket", "mechanic"));
		assertTrue(subscriber.values.isEmpty());
	}

	@Test
	void replayHistoryIsBoundedToTheMostRecentThousandEvents() {
		for (int i = 0; i <= 1_000; i++) {
			publish(event("event-" + i, "ticket", "mechanic"));
		}
		RecordingObserver<InspectionEvent> subscriber = new RecordingObserver<>();
		service.subscribe(EventSubscription.getDefaultInstance(), subscriber);

		assertEquals(1_000, subscriber.values.size());
		assertEquals("event-1", subscriber.values.get(0).getEventId());
		assertEquals("event-1000", subscriber.values.get(999).getEventId());
	}

	@Test
	void supportsClientStreamingAndBidirectionalStreaming() {
		RecordingObserver<BatchEventAcknowledgement> batchResp = new RecordingObserver<>();
		StreamObserver<InspectionEvent> reqStream = service.publishEventStream(batchResp);
		reqStream.onNext(event("stream-1", "t-1", "m-1"));
		reqStream.onNext(event("stream-1", "t-1", "m-1")); // duplicate
		reqStream.onNext(event("stream-2", "t-2", "m-2"));
		reqStream.onCompleted();

		assertTrue(batchResp.completed);
		assertEquals(2, batchResp.values.get(0).getAcceptedCount());
		assertEquals(1, batchResp.values.get(0).getDuplicateCount());

		RecordingObserver<InspectionEvent> bidiOut = new RecordingObserver<>();
		StreamObserver<EventSubscription> bidiIn = service.streamEvents(bidiOut);
		bidiIn.onNext(EventSubscription.newBuilder().setTicketId("t-2").build());
		assertEquals(List.of("stream-2"), bidiOut.values.stream().map(InspectionEvent::getEventId).toList());
		bidiIn.onCompleted();
	}

	private void assertInvalid(InspectionEvent event, String description) {
		RecordingObserver<EventAcknowledgement> response = new RecordingObserver<>();
		service.publishEvent(event, response);
		assertEquals(Status.Code.INVALID_ARGUMENT, Status.fromThrowable(response.error).getCode());
		assertTrue(Status.fromThrowable(response.error).getDescription().contains(description));
	}

	private RecordingObserver<EventAcknowledgement> publish(InspectionEvent event) {
		RecordingObserver<EventAcknowledgement> response = new RecordingObserver<>();
		service.publishEvent(event, response);
		assertNull(response.error);
		assertTrue(response.completed);
		return response;
	}

	private static InspectionEvent event(String id, String ticket, String mechanic) {
		return event(id, ticket, mechanic, "garage");
	}

	private static InspectionEvent event(String id, String ticket, String mechanic, String garage) {
		return InspectionEvent.newBuilder()
				.setEventId(id)
				.setTicketId(ticket)
				.setAssignmentId("assignment")
				.setMechanicId(mechanic)
				.setStatus("IN_PROGRESS")
				.setOccurredAt("2026-12-01T10:00:00Z")
				.setGarageId(garage)
				.build();
	}

	private static final class RecordingObserver<T> implements StreamObserver<T> {
		private final List<T> values = new ArrayList<>();
		private Throwable error;
		private boolean completed;

		@Override public void onNext(T value) { values.add(value); }
		@Override public void onError(Throwable error) { this.error = error; }
		@Override public void onCompleted() { completed = true; }
	}

	private static final class CancellableObserver extends ServerCallStreamObserver<InspectionEvent> {
		private final List<InspectionEvent> values = new ArrayList<>();
		private Runnable cancelHandler;

		@Override public void onNext(InspectionEvent value) { values.add(value); }
		@Override public void onError(Throwable error) { }
		@Override public void onCompleted() { }
		@Override public boolean isCancelled() { return false; }
		@Override public void setOnCancelHandler(Runnable handler) { cancelHandler = handler; }
		@Override public void setCompression(String compression) { }
		@Override public boolean isReady() { return true; }
		@Override public void setOnReadyHandler(Runnable handler) { }
		@Override public void request(int count) { }
		@Override public void setMessageCompression(boolean enabled) { }
		@Override public void disableAutoInboundFlowControl() { }

		private void cancel() {
			cancelHandler.run();
		}
	}
}
