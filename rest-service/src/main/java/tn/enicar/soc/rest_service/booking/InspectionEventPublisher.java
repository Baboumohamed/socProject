package tn.enicar.soc.rest_service.booking;

import java.time.OffsetDateTime;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import io.grpc.CallOptions;
import io.grpc.Channel;
import io.grpc.ClientCall;
import io.grpc.ClientInterceptor;
import io.grpc.ForwardingClientCall;
import io.grpc.Metadata;
import io.grpc.MethodDescriptor;
import io.grpc.StatusRuntimeException;
import tn.enicar.soc.grpc_service.proto.InspectionEvent;
import tn.enicar.soc.grpc_service.proto.InspectionEventsGrpc;

@Component
public class InspectionEventPublisher {

	private static final Metadata.Key<String> INTERNAL_TOKEN_KEY =
			Metadata.Key.of("x-internal-token", Metadata.ASCII_STRING_MARSHALLER);

	private final InspectionEventsGrpc.InspectionEventsBlockingStub client;

	public InspectionEventPublisher(GrpcChannelFactory channels,
			@Value("${autoinspect.internal-token:dev-internal-token-2026}") String internalToken) {
		Channel channel = channels.createChannel("inspection-events");
		this.client = InspectionEventsGrpc.newBlockingStub(channel)
				.withInterceptors(new InternalTokenClientInterceptor(internalToken));
	}

	public void publish(InspectionTicket ticket) {
		Long garageId = ticket.getGarage().getId();
		InspectionEvent event = InspectionEvent.newBuilder()
				.setEventId("ticket-" + ticket.getId() + "-" + ticket.getStatus() + "-v" + ticket.getVersion())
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

	private static final class InternalTokenClientInterceptor implements ClientInterceptor {
		private final String token;

		private InternalTokenClientInterceptor(String token) {
			this.token = token;
		}

		@Override
		public <ReqT, RespT> ClientCall<ReqT, RespT> interceptCall(
				MethodDescriptor<ReqT, RespT> method, CallOptions callOptions, Channel next) {
			return new ForwardingClientCall.SimpleForwardingClientCall<>(next.newCall(method, callOptions)) {
				@Override
				public void start(Listener<RespT> responseListener, Metadata headers) {
					if (token != null && !token.isBlank()) {
						headers.put(INTERNAL_TOKEN_KEY, token);
					}
					super.start(responseListener, headers);
				}
			};
		}
	}
}
