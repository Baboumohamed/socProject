package tn.enicar.soc.rest_service.audit;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/audit-logs")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAuditController {

	private final AuditLogService auditLogs;

	public AdminAuditController(AuditLogService auditLogs) {
		this.auditLogs = auditLogs;
	}

	@GetMapping
	public Page<AuditLog> search(
			@RequestParam(required = false) String action,
			@RequestParam(required = false) String entityType,
			@RequestParam(required = false) OffsetDateTime from,
			@RequestParam(required = false) OffsetDateTime to,
			Pageable pageable) {
		return auditLogs.search(action, entityType, from, to, pageable);
	}

	@GetMapping(value = "/export", produces = "text/csv")
	public ResponseEntity<byte[]> exportCsv(
			@RequestParam(required = false) String action,
			@RequestParam(required = false) String entityType,
			@RequestParam(required = false) OffsetDateTime from,
			@RequestParam(required = false) OffsetDateTime to) {
		List<AuditLog> rows = auditLogs.search(action, entityType, from, to, PageRequest.of(0, 1000)).getContent();
		StringBuilder sb = new StringBuilder("id,createdAt,actorId,actorEmail,actorRole,action,entityType,entityId,correlationId,details\n");
		for (AuditLog row : rows) {
			sb.append(row.getId()).append(',')
					.append(csv(row.getCreatedAt())).append(',')
					.append(csv(row.getActorId())).append(',')
					.append(csv(row.getActorEmail())).append(',')
					.append(csv(row.getActorRole())).append(',')
					.append(csv(row.getAction())).append(',')
					.append(csv(row.getEntityType())).append(',')
					.append(csv(row.getEntityId())).append(',')
					.append(csv(row.getCorrelationId())).append(',')
					.append(csv(row.getDetails())).append('\n');
		}
		return ResponseEntity.ok()
				.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"audit-logs.csv\"")
				.header("X-Content-Type-Options", "nosniff")
				.contentType(MediaType.parseMediaType("text/csv; charset=utf-8"))
				.body(sb.toString().getBytes(StandardCharsets.UTF_8));
	}

	private static String csv(Object value) {
		if (value == null) return "";
		String s = value.toString().replace("\"", "\"\"");
		return "\"" + s + "\"";
	}
}

