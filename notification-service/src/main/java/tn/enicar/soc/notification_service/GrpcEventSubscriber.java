package tn.enicar.soc.notification_service;

import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import io.grpc.CallOptions;
import io.grpc.Channel;
import io.grpc.ClientCall;
import io.grpc.ClientInterceptor;
import io.grpc.ForwardingClientCall;
import io.grpc.Metadata;
import io.grpc.MethodDescriptor;
import jakarta.annotation.PreDestroy;
import tn.enicar.soc.grpc_service.proto.EventSubscription;
import tn.enicar.soc.grpc_service.proto.InspectionEvent;
import tn.enicar.soc.grpc_service.proto.InspectionEventsGrpc;

@Component
public class GrpcEventSubscriber {

	private static final Logger log = LoggerFactory.getLogger(GrpcEventSubscriber.class);
	private static final Metadata.Key<String> INTERNAL_TOKEN_KEY =
			Metadata.Key.of("x-internal-token", Metadata.ASCII_STRING_MARSHALLER);

	private final NotificationService notifications;
	private final RestClient restClient;
	private final String internalToken;
	private final boolean enabled;
	private final InspectionEventsGrpc.InspectionEventsBlockingStub stub;
	private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "grpc-event-subscriber");
		t.setDaemon(true);
		return t;
	});
	private final AtomicBoolean running = new AtomicBoolean(true);

	public GrpcEventSubscriber(NotificationService notifications,
			GrpcChannelFactory channels,
			RestClient.Builder restClientBuilder,
			@Value("${autoinspect.rest.url:http://localhost:8081}") String restUrl,
			@Value("${autoinspect.internal-token:dev-internal-token-2026}") String internalToken,
			@Value("${autoinspect.grpc.subscriber.enabled:true}") boolean enabled) {
		this.notifications = notifications;
		this.restClient = restClientBuilder.baseUrl(restUrl).build();
		this.internalToken = internalToken;
		this.enabled = enabled;
		Channel channel = channels.createChannel("inspection-events");
		this.stub = InspectionEventsGrpc.newBlockingStub(channel).withInterceptors(new InternalTokenClientInterceptor(internalToken));
	}

	@EventListener(ApplicationReadyEvent.class)
	public void start() {
		if (!enabled) {
			return;
		}
		executor.submit(this::subscribeLoop);
	}

	private void subscribeLoop() {
		while (running.get()) {
			try {
				Iterator<InspectionEvent> stream = stub.subscribe(EventSubscription.newBuilder().build());
				while (running.get() && stream.hasNext()) {
					handleEvent(stream.next());
				}
			} catch (Exception ex) {
				if (running.get()) {
					log.debug("gRPC subscription interrupted ({}); retrying in 5s", ex.getMessage());
					try {
						Thread.sleep(5000);
					} catch (InterruptedException ie) {
						Thread.currentThread().interrupt();
						return;
					}
				}
			}
		}
	}

	void handleEvent(InspectionEvent event) {
		Long ticketId;
		try {
			ticketId = Long.parseLong(event.getTicketId());
		} catch (NumberFormatException ex) {
			return;
		}
		Participants participants = fetchParticipants(ticketId);
		if (participants == null) {
			return;
		}
		Set<Long> targets = new LinkedHashSet<>();
		if (participants.buyerUserId() != null) targets.add(participants.buyerUserId());
		if (participants.sellerUserId() != null) targets.add(participants.sellerUserId());
		if (participants.garageUserId() != null) targets.add(participants.garageUserId());

		String title = "Inspection #" + ticketId + " -> " + event.getStatus();
		String message = "Inspection ticket #" + ticketId + " at " + participants.garageName()
				+ " is now " + event.getStatus() + ".";
		for (Long userId : targets) {
			notifications.createAndPush(userId, event.getEventId(), ticketId,
					"TICKET_" + event.getStatus(), title, message);
		}
	}

	private Participants fetchParticipants(Long ticketId) {
		try {
			return restClient.get()
					.uri("/api/internal/bookings/{id}/participants", ticketId)
					.header("X-Internal-Token", internalToken)
					.retrieve()
					.body(Participants.class);
		} catch (RuntimeException ex) {
			return null;
		}
	}

	@PreDestroy
	public void stop() {
		running.set(false);
		executor.shutdownNow();
	}

	private record Participants(Long ticketId, Long buyerUserId, Long sellerUserId,
			Long garageUserId, String garageName) {
	}

	private static class InternalTokenClientInterceptor implements ClientInterceptor {
		private final String token;

		InternalTokenClientInterceptor(String token) {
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
