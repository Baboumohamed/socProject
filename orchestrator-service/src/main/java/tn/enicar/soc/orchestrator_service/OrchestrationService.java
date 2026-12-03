package tn.enicar.soc.orchestrator_service;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.timelimiter.TimeLimiter;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;

@Service
public class OrchestrationService {

	private static final Logger log = LoggerFactory.getLogger(OrchestrationService.class);
	private static final String SOAP_NS = "http://enicar.tn/soc/garage-verification";

	private final WorkflowExecutionRepository repository;
	private final RestClient restClient;
	private final RestClient notificationClient;
	private final RestClient soapClient;
	private final String soapApiKey;
	private final String internalToken;
	private final boolean reconcileEnabled;
	private final CircuitBreaker circuitBreaker;
	private final Retry retry;
	private final TimeLimiter timeLimiter;
	private final ExecutorService executor = Executors.newCachedThreadPool();

	public OrchestrationService(
			WorkflowExecutionRepository repository,
			RestClient.Builder restBuilder,
			@Value("${autoinspect.rest.url:http://localhost:8081}") String restUrl,
			@Value("${autoinspect.notification.url:http://localhost:8084}") String notificationUrl,
			@Value("${autoinspect.soap.url:http://localhost:8082/ws}") String soapUrl,
			@Value("${autoinspect.soap.api-key:dev-soap-api-key-2026}") String soapApiKey,
			@Value("${autoinspect.internal-token:dev-internal-token-2026}") String internalToken,
			@Value("${autoinspect.orchestrator.reconcile-enabled:true}") boolean reconcileEnabled) {
		this.repository = repository;
		this.restClient = restBuilder.baseUrl(restUrl).build();
		this.notificationClient = restBuilder.baseUrl(notificationUrl).build();
		this.soapClient = restBuilder.baseUrl(soapUrl).build();
		this.soapApiKey = soapApiKey;
		this.internalToken = internalToken;
		this.reconcileEnabled = reconcileEnabled;

		this.circuitBreaker = CircuitBreaker.of("downstream", CircuitBreakerConfig.custom()
				.slidingWindowSize(10)
				.failureRateThreshold(60)
				.waitDurationInOpenState(Duration.ofSeconds(15))
				.build());
		this.retry = Retry.of("downstream", RetryConfig.custom()
				.maxAttempts(2)
				.waitDuration(Duration.ofMillis(200))
				.build());
		this.timeLimiter = TimeLimiter.of("downstream", TimeLimiterConfig.custom()
				.timeoutDuration(Duration.ofSeconds(5))
				.build());
	}

	@Transactional
	public WorkflowExecution executeBookingWorkflow(Long userId, String authHeader,
			String idempotencyKey, Map<String, Object> bookingRequest) {
		if (idempotencyKey != null && !idempotencyKey.isBlank()) {
			var existing = repository.findByIdempotencyKey(idempotencyKey.trim());
			if (existing.isPresent()) {
				return existing.get();
			}
		}

		WorkflowExecution exec = repository.save(new WorkflowExecution(
				UUID.randomUUID().toString(), "BOOKING_WORKFLOW",
				clean(idempotencyKey), userId, "STARTED", "CREATE_BOOKING"));

		Map<String, Object> createdBooking;
		try {
			createdBooking = guarded(() -> restClient.post().uri("/api/bookings")
					.header("Authorization", authHeader)
					.body(bookingRequest)
					.retrieve()
					.body(new ParameterizedTypeReference<Map<String, Object>>() {}));
		} catch (Exception ex) {
			exec.fail("CREATE_BOOKING", "FAILED", ex.getMessage());
			return repository.save(exec);
		}

		String ticketId = String.valueOf(createdBooking.get("id"));
		try {
			guarded(() -> {
				notificationClient.post().uri("/api/internal/notifications")
						.header("X-Internal-Token", internalToken)
						.body(Map.of(
								"userId", userId,
								"eventId", "wf-booking-" + ticketId,
								"ticketId", Long.parseLong(ticketId),
								"type", "WORKFLOW_BOOKING_CREATED",
								"title", "Booking #" + ticketId + " Confirmed",
								"message", "Your inspection booking #" + ticketId + " was orchestrated successfully."))
						.retrieve()
						.toBodilessEntity();
				return true;
			});
			exec.complete(ticketId, "{\"bookingId\":" + ticketId + "}");
			return repository.save(exec);
		} catch (Exception notifyFailure) {
			// Compensation step: cancel the created booking if post-booking step fails critically
			try {
				restClient.post().uri("/api/bookings/{id}/cancel", ticketId)
						.header("Authorization", authHeader)
						.body(Map.of("reason", "Orchestration compensation after downstream failure"))
						.retrieve()
						.toBodilessEntity();
				exec.fail("COMPENSATED_CANCEL_BOOKING", "COMPENSATED", notifyFailure.getMessage());
			} catch (Exception compEx) {
				exec.fail("COMPENSATION_FAILED", "FAILED",
						notifyFailure.getMessage() + " | comp: " + compEx.getMessage());
			}
			return repository.save(exec);
		}
	}

	@Transactional
	public WorkflowExecution executeGarageOnboardingWorkflow(Long userId, String authHeader,
			String idempotencyKey, Map<String, Object> garageApplication) {
		if (idempotencyKey != null && !idempotencyKey.isBlank()) {
			var existing = repository.findByIdempotencyKey(idempotencyKey.trim());
			if (existing.isPresent()) {
				return existing.get();
			}
		}

		WorkflowExecution exec = repository.save(new WorkflowExecution(
				UUID.randomUUID().toString(), "GARAGE_ONBOARDING",
				clean(idempotencyKey), userId, "STARTED", "SUBMIT_APPLICATION"));

		try {
			Map<String, Object> created = guarded(() -> restClient.post().uri("/api/garages/applications")
					.header("Authorization", authHeader)
					.body(garageApplication)
					.retrieve()
					.body(new ParameterizedTypeReference<Map<String, Object>>() {}));
			String garageId = String.valueOf(created.get("id"));
			// Verify SOAP record exists
			guarded(() -> callSoap("getGarageVerificationRequest", "<gv:garageId>" + garageId + "</gv:garageId>"));
			exec.complete(garageId, "{\"garageId\":" + garageId + ",\"status\":\"PENDING\"}");
		} catch (Exception ex) {
			exec.fail("GARAGE_ONBOARDING", "FAILED", ex.getMessage());
		}
		return repository.save(exec);
	}

	@Transactional
	public WorkflowExecution executeReportCompletionWorkflow(Long userId, String authHeader,
			String idempotencyKey, Long ticketId, Map<String, Object> certifyPayload) {
		if (idempotencyKey != null && !idempotencyKey.isBlank()) {
			var existing = repository.findByIdempotencyKey(idempotencyKey.trim());
			if (existing.isPresent()) {
				return existing.get();
			}
		}

		WorkflowExecution exec = repository.save(new WorkflowExecution(
				UUID.randomUUID().toString(), "REPORT_COMPLETION",
				clean(idempotencyKey), userId, "STARTED", "SUBMIT_REPORT"));

		Map<String, Object> submittedReport;
		try {
			submittedReport = guarded(() -> restClient.post().uri("/api/bookings/{id}/report/submit", ticketId)
					.header("Authorization", authHeader)
					.retrieve()
					.body(new ParameterizedTypeReference<Map<String, Object>>() {}));
		} catch (Exception ex) {
			exec.fail("SUBMIT_REPORT", "FAILED", ex.getMessage());
			return repository.save(exec);
		}

		try {
			String recordId = "cert-" + ticketId;
			String garageId = String.valueOf(submittedReport.get("garageId"));
			String verdict = String.valueOf(submittedReport.get("overallVerdict"));
			String inspector = submittedReport.get("inspectorName") != null
					? String.valueOf(submittedReport.get("inspectorName")) : "Inspector";
			String vin = certifyPayload != null && certifyPayload.get("vehicleVin") != null
					? String.valueOf(certifyPayload.get("vehicleVin")) : "";
			guarded(() -> callSoap("recordCertifiedInspectionRequest",
					"<gv:recordId>" + escape(recordId) + "</gv:recordId>"
							+ "<gv:ticketId>" + ticketId + "</gv:ticketId>"
							+ "<gv:garageId>" + escape(garageId) + "</gv:garageId>"
							+ "<gv:vehicleVin>" + escape(vin) + "</gv:vehicleVin>"
							+ "<gv:overallVerdict>" + escape(verdict) + "</gv:overallVerdict>"
							+ "<gv:inspectorName>" + escape(inspector) + "</gv:inspectorName>"));
			exec.complete(String.valueOf(ticketId), "{\"ticketId\":" + ticketId + ",\"recordId\":\"" + recordId + "\"}");
		} catch (Exception ex) {
			exec.fail("SOAP_CERTIFY", "FAILED", ex.getMessage());
		}
		return repository.save(exec);
	}

	@Scheduled(fixedDelayString = "${autoinspect.orchestrator.reconcile-ms:60000}")
	public void reconcilePendingGarages() {
		if (!reconcileEnabled) {
			return;
		}
		try {
			List<Map<String, Object>> pending = restClient.get()
					.uri("/api/internal/garages/pending-reconciliation")
					.header("X-Internal-Token", internalToken)
					.retrieve()
					.body(new ParameterizedTypeReference<>() {});
			if (pending == null || pending.isEmpty()) return;

			for (Map<String, Object> g : pending) {
				String garageId = String.valueOf(g.get("id"));
				try {
					String soapResp = callSoap("getGarageVerificationRequest",
							"<gv:garageId>" + escape(garageId) + "</gv:garageId>");
					if (soapResp != null && soapResp.contains(">APPROVED<")) {
						restClient.post().uri("/api/internal/garages/{id}/reconcile-status", garageId)
								.header("X-Internal-Token", internalToken)
								.body(Map.of("status", "APPROVED", "reviewNotes", "Reconciled from SOAP registry"))
								.retrieve().toBodilessEntity();
					} else if (soapResp != null && soapResp.contains(">REJECTED<")) {
						restClient.post().uri("/api/internal/garages/{id}/reconcile-status", garageId)
								.header("X-Internal-Token", internalToken)
								.body(Map.of("status", "REJECTED", "reviewNotes", "Reconciled from SOAP registry"))
								.retrieve().toBodilessEntity();
					}
				} catch (Exception ex) {
					log.debug("Garage {} reconciliation skipped: {}", garageId, ex.getMessage());
				}
			}
		} catch (Exception ex) {
			log.debug("Pending garage reconciliation cycle skipped: {}", ex.getMessage());
		}
	}

	public WorkflowExecution getExecution(String id, Long userId, String role) {
		WorkflowExecution exec = repository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Workflow not found"));
		if (!"ADMIN".equalsIgnoreCase(role) && !userId.equals(exec.getUserId())) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Workflow not found");
		}
		return exec;
	}

	public List<WorkflowExecution> listForUser(Long userId) {
		return repository.findAllByUserIdOrderByCreatedAtDesc(userId);
	}

	private <T> T guarded(Supplier<T> supplier) {
		Supplier<T> decorated = CircuitBreaker.decorateSupplier(circuitBreaker,
				Retry.decorateSupplier(retry, supplier));
		try {
			return timeLimiter.executeFutureSupplier(
					() -> CompletableFuture.supplyAsync(decorated, executor));
		} catch (RuntimeException ex) {
			throw ex;
		} catch (Exception ex) {
			throw new IllegalStateException("Downstream workflow call failed", ex);
		}
	}

	private String callSoap(String op, String innerXml) {
		String body = """
				<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/"
				               xmlns:gv="%s">
				  <soap:Header><gv:ApiKey>%s</gv:ApiKey></soap:Header>
				  <soap:Body><gv:%s>%s</gv:%s></soap:Body>
				</soap:Envelope>
				""".formatted(SOAP_NS, escape(soapApiKey), op, innerXml, op);
		return soapClient.post()
				.header("Content-Type", "text/xml; charset=utf-8")
				.body(body)
				.retrieve()
				.body(String.class);
	}

	private static String clean(String v) {
		return (v == null || v.isBlank()) ? null : v.trim();
	}

	private static String escape(String v) {
		return v == null ? "" : v.replace("&", "&amp;").replace("<", "&lt;")
				.replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;");
	}
}
