package tn.enicar.soc.rest_service.booking;

import java.time.OffsetDateTime;
import java.util.concurrent.TimeUnit;

import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import io.grpc.StatusRuntimeException;
import tn.enicar.soc.grpc_service.proto.InspectionEvent;
import tn.enicar.soc.grpc_service.proto.InspectionEventsGrpc;

@Component
public class InspectionEventPublisher {

	private final InspectionEventsGrpc.InspectionEventsBlockingStub client;

	public InspectionEventPublisher(GrpcChannelFactory channels) {
		this.client = InspectionEventsGrpc.newBlockingStub(channels.createChannel("inspection-events"));
	}

	public void publish(InspectionTicket ticket) {
		Long garageId = ticket.getGarage().getId();
		InspectionEvent event = InspectionEvent.newBuilder()
				.setEventId("ticket-" + ticket.getId() + "-" + ticket.getStatus())
				.setTicketId(ticket.getId().toString())
				.setAssignmentId("ticket-" + ticket.getId() + "-garage-" + garageId)
				.setGarageId(garageId.toString())
				.setStatus(ticket.getStatus().name())
				.setOccurredAt(OffsetDateTime.now().toString())
				.build();
		try {
			client.withDeadlineAfter(2, TimeUnit.SECONDS).publishEvent(event);
		} catch (StatusRuntimeException exception) {
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"Inspection event service is unavailable", exception);
		}
	}
}
