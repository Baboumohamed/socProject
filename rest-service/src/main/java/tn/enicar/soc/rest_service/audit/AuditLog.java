package tn.enicar.soc.rest_service.audit;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "audit_logs")
public class AuditLog {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Long actorId;

	@Column(length = 254)
	private String actorEmail;

	@Column(length = 30)
	private String actorRole;

	@Column(nullable = false, length = 80)
	private String action;

	@Column(nullable = false, length = 60)
	private String entityType;

	@Column(nullable = false, length = 64)
	private String entityId;

	@Column(length = 2000)
	private String details;

	@Column(length = 64)
	private String correlationId;

	@Column(nullable = false, updatable = false)
	private OffsetDateTime createdAt = OffsetDateTime.now();

	protected AuditLog() {
	}

	public AuditLog(Long actorId, String actorEmail, String actorRole, String action,
			String entityType, String entityId, String details, String correlationId) {
		this.actorId = actorId;
		this.actorEmail = actorEmail;
		this.actorRole = actorRole;
		this.action = action;
		this.entityType = entityType;
		this.entityId = entityId;
		this.details = details;
		this.correlationId = correlationId;
		this.createdAt = OffsetDateTime.now();
	}

	public Long getId() { return id; }
	public Long getActorId() { return actorId; }
	public String getActorEmail() { return actorEmail; }
	public String getActorRole() { return actorRole; }
	public String getAction() { return action; }
	public String getEntityType() { return entityType; }
	public String getEntityId() { return entityId; }
	public String getDetails() { return details; }
	public String getCorrelationId() { return correlationId; }
	public OffsetDateTime getCreatedAt() { return createdAt; }
}

