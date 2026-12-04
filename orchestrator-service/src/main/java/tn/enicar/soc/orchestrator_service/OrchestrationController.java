package tn.enicar.soc.orchestrator_service;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workflows")
public class OrchestrationController {

	private final OrchestrationService orchestration;

	public OrchestrationController(OrchestrationService orchestration) {
		this.orchestration = orchestration;
	}

	@PostMapping("/bookings")
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER')")
	public ResponseEntity<WorkflowExecution> book(
			@AuthenticationPrincipal Jwt jwt,
			@RequestHeader("Authorization") String authHeader,
			@RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
			@RequestBody Map<String, Object> body) {
		Long userId = Long.parseLong(jwt.getSubject());
		WorkflowExecution exec = orchestration.executeBookingWorkflow(userId, authHeader, idempotencyKey, body);
		HttpStatus status = "COMPLETED".equals(exec.getStatus()) ? HttpStatus.CREATED : HttpStatus.BAD_GATEWAY;
		return ResponseEntity.status(status).body(exec);
	}

	@PostMapping("/garages/onboard")
	@PreAuthorize("hasRole('GARAGE')")
	public ResponseEntity<WorkflowExecution> onboardGarage(
			@AuthenticationPrincipal Jwt jwt,
			@RequestHeader("Authorization") String authHeader,
			@RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
			@RequestBody Map<String, Object> body) {
		Long userId = Long.parseLong(jwt.getSubject());
		WorkflowExecution exec = orchestration.executeGarageOnboardingWorkflow(userId, authHeader, idempotencyKey, body);
		HttpStatus status = "COMPLETED".equals(exec.getStatus()) ? HttpStatus.CREATED : HttpStatus.BAD_GATEWAY;
		return ResponseEntity.status(status).body(exec);
	}

	@PostMapping("/reports/{ticketId}/complete")
	@PreAuthorize("hasRole('GARAGE')")
	public ResponseEntity<WorkflowExecution> completeReport(
			@AuthenticationPrincipal Jwt jwt,
			@RequestHeader("Authorization") String authHeader,
			@RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
			@PathVariable Long ticketId,
			@RequestBody(required = false) Map<String, Object> body) {
		Long userId = Long.parseLong(jwt.getSubject());
		WorkflowExecution exec = orchestration.executeReportCompletionWorkflow(userId, authHeader, idempotencyKey, ticketId, body);
		HttpStatus status = "COMPLETED".equals(exec.getStatus()) ? HttpStatus.OK : HttpStatus.BAD_GATEWAY;
		return ResponseEntity.status(status).body(exec);
	}

	@GetMapping
	public List<WorkflowExecution> mine(@AuthenticationPrincipal Jwt jwt) {
		return orchestration.listForUser(Long.parseLong(jwt.getSubject()));
	}

	@GetMapping("/{id}")
	public WorkflowExecution get(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
		return orchestration.getExecution(id, Long.parseLong(jwt.getSubject()), jwt.getClaimAsString("role"));
	}
}
