package tn.enicar.soc.rest_service.user;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.enicar.soc.rest_service.audit.AuditLogService;
import tn.enicar.soc.rest_service.security.RefreshTokenService;
import tn.enicar.soc.rest_service.user.AccountController.AccountResponse;

@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

	private final UserAccountRepository users;
	private final RefreshTokenService refreshTokens;
	private final AuditLogService auditLogs;

	public AdminUserController(UserAccountRepository users, RefreshTokenService refreshTokens,
			AuditLogService auditLogs) {
		this.users = users;
		this.refreshTokens = refreshTokens;
		this.auditLogs = auditLogs;
	}

	@GetMapping
	public Page<AccountResponse> list(
			@RequestParam(required = false) UserRole role,
			@RequestParam(required = false) Boolean enabled,
			@RequestParam(required = false) String q,
			Pageable pageable) {
		String normalizedQ = (q == null || q.isBlank()) ? null : q.trim();
		return users.search(role, enabled, normalizedQ, pageable).map(AccountResponse::from);
	}

	@PatchMapping("/{id}/enabled")
	@Transactional
	public AccountResponse setEnabled(@AuthenticationPrincipal UserAccount admin,
			@PathVariable Long id, @Valid @RequestBody ToggleEnabledRequest request) {
		if (admin.getId().equals(id) && !request.enabled()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Administrators cannot suspend their own account");
		}
		UserAccount target = users.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
		target.setEnabled(request.enabled());
		if (!request.enabled()) {
			refreshTokens.revokeAllForUser(target.getId());
		}
		auditLogs.record(admin,
				request.enabled() ? "USER_ENABLED" : "USER_SUSPENDED",
				"UserAccount",
				target.getId(),
				request.reason() != null ? request.reason() : "Admin user status change");
		return AccountResponse.from(target);
	}

	public record ToggleEnabledRequest(
			@NotNull Boolean enabled,
			@Size(max = 500) String reason) {
	}
}

