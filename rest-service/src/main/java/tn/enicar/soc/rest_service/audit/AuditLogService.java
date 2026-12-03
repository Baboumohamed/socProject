package tn.enicar.soc.rest_service.audit;

import java.time.OffsetDateTime;

import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.enicar.soc.rest_service.user.UserAccount;

@Service
public class AuditLogService {

	private final AuditLogRepository repository;

	public AuditLogService(AuditLogRepository repository) {
		this.repository = repository;
	}

	@Transactional
	public AuditLog record(UserAccount actor, String action, String entityType, Object entityId, String details) {
		String correlationId = MDC.get("correlationId");
		AuditLog entry = new AuditLog(
				actor != null ? actor.getId() : null,
				actor != null ? actor.getEmail() : "system",
				actor != null ? actor.getRole().name() : "SYSTEM",
				action,
				entityType,
				String.valueOf(entityId),
				truncate(details, 2000),
				correlationId);
		return repository.save(entry);
	}

	@Transactional(readOnly = true)
	public Page<AuditLog> search(String action, String entityType, OffsetDateTime from, OffsetDateTime to,
			Pageable pageable) {
		return repository.search(normalize(action), normalize(entityType), from, to, pageable);
	}

	private static String normalize(String value) {
		return (value == null || value.isBlank()) ? null : value.trim();
	}

	private static String truncate(String value, int max) {
		if (value == null) return null;
		return value.length() <= max ? value : value.substring(0, max);
	}
}

