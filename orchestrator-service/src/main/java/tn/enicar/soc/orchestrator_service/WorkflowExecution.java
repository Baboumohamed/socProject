package tn.enicar.soc.orchestrator_service;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "workflow_executions")
public class WorkflowExecution {

	@Id
	@Column(length = 64)
	private String id;

	@Column(nullable = false, length = 60)
	private String workflowType;

	@Column(unique = true, length = 128)
	private String idempotencyKey;

	private Long userId;

	@Column(nullable = false, length = 30)
	private String status;

	@Column(nullable = false, length = 80)
	private String currentStep;

	@Column(length = 64)
	private String referenceId;

	@Column(length = 4000)
	private String resultPayload;

	@Column(length = 1000)
	private String errorMessage;

	@Column(nullable = false, updatable = false)
	private OffsetDateTime createdAt = OffsetDateTime.now();

	@Column(nullable = false)
	private OffsetDateTime updatedAt = OffsetDateTime.now();

	protected WorkflowExecution() {
	}

	public WorkflowExecution(String id, String workflowType, String idempotencyKey, Long userId,
			String status, String currentStep) {
		this.id = id;
		this.workflowType = workflowType;
		this.idempotencyKey = idempotencyKey;
		this.userId = userId;
		this.status = status;
		this.currentStep = currentStep;
		OffsetDateTime now = OffsetDateTime.now();
		this.createdAt = now;
		this.updatedAt = now;
	}

	public void complete(String referenceId, String resultPayload) {
		this.status = "COMPLETED";
		this.currentStep = "DONE";
		this.referenceId = referenceId;
		this.resultPayload = resultPayload;
		this.updatedAt = OffsetDateTime.now();
	}

	public void fail(String step, String status, String errorMessage) {
		this.status = status;
		this.currentStep = step;
		this.errorMessage = errorMessage != null && errorMessage.length() > 1000
				? errorMessage.substring(0, 1000) : errorMessage;
		this.updatedAt = OffsetDateTime.now();
	}

	public String getId() { return id; }
	public String getWorkflowType() { return workflowType; }
	public String getIdempotencyKey() { return idempotencyKey; }
	public Long getUserId() { return userId; }
	public String getStatus() { return status; }
	public String getCurrentStep() { return currentStep; }
	public String getReferenceId() { return referenceId; }
	public String getResultPayload() { return resultPayload; }
	public String getErrorMessage() { return errorMessage; }
	public OffsetDateTime getCreatedAt() { return createdAt; }
	public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
