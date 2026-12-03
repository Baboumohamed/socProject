package tn.enicar.soc.rest_service.catalog;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.enicar.soc.rest_service.audit.AuditLogService;
import tn.enicar.soc.rest_service.user.UserAccount;

@RestController
@RequestMapping("/api")
public class InspectionPackageController {

	private final InspectionPackageRepository packages;
	private final AuditLogService auditLogs;

	public InspectionPackageController(InspectionPackageRepository packages, AuditLogService auditLogs) {
		this.packages = packages;
		this.auditLogs = auditLogs;
	}

	@GetMapping("/packages")
	public List<PackageResponse> list() {
		return packages.findAllByActiveTrueOrderByPriceAsc().stream()
				.map(PackageResponse::from)
				.toList();
	}

	@GetMapping("/packages/{id}")
	public PackageResponse get(@PathVariable Long id) {
		return packages.findById(id)
				.filter(InspectionPackage::isActive)
				.map(PackageResponse::from)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inspection package not found"));
	}

	@GetMapping("/admin/packages")
	@PreAuthorize("hasRole('ADMIN')")
	public List<PackageResponse> listAllAdmin() {
		return packages.findAllByOrderByPriceAsc().stream().map(PackageResponse::from).toList();
	}

	@PostMapping("/admin/packages")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('ADMIN')")
	@Transactional
	public PackageResponse create(@AuthenticationPrincipal UserAccount admin,
			@Valid @RequestBody CreatePackageRequest request) {
		String code = request.code().trim().toUpperCase(Locale.ROOT);
		if (packages.findByCode(code).isPresent()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Package code already exists");
		}
		InspectionPackage saved = packages.save(new InspectionPackage(
				code, request.name().trim(), request.description().trim(),
				request.price(), request.estimatedMinutes()));
		auditLogs.record(admin, "PACKAGE_CREATED", "InspectionPackage", saved.getId(), "code=" + code);
		return PackageResponse.from(saved);
	}

	@PutMapping("/admin/packages/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	@Transactional
	public PackageResponse update(@AuthenticationPrincipal UserAccount admin,
			@PathVariable Long id, @Valid @RequestBody UpdatePackageRequest request) {
		InspectionPackage pkg = packages.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inspection package not found"));
		pkg.update(request.name().trim(), request.description().trim(), request.price(),
				request.estimatedMinutes(), request.active() == null ? pkg.isActive() : request.active());
		auditLogs.record(admin, "PACKAGE_UPDATED", "InspectionPackage", pkg.getId(), "active=" + pkg.isActive());
		return PackageResponse.from(pkg);
	}

	@DeleteMapping("/admin/packages/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("hasRole('ADMIN')")
	@Transactional
	public void deactivate(@AuthenticationPrincipal UserAccount admin, @PathVariable Long id) {
		InspectionPackage pkg = packages.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inspection package not found"));
		pkg.setActive(false);
		auditLogs.record(admin, "PACKAGE_DEACTIVATED", "InspectionPackage", pkg.getId(), "code=" + pkg.getCode());
	}

	public record CreatePackageRequest(
			@NotBlank @Size(max = 40) String code,
			@NotBlank @Size(max = 100) String name,
			@NotBlank @Size(max = 1000) String description,
			@NotNull @DecimalMin("1.00") BigDecimal price,
			@Min(15) @Max(480) int estimatedMinutes) {
	}

	public record UpdatePackageRequest(
			@NotBlank @Size(max = 100) String name,
			@NotBlank @Size(max = 1000) String description,
			@NotNull @DecimalMin("1.00") BigDecimal price,
			@Min(15) @Max(480) int estimatedMinutes,
			Boolean active) {
	}

	public record PackageResponse(Long id, String code, String name, String description,
			BigDecimal price, int estimatedMinutes, boolean active) {
		public static PackageResponse from(InspectionPackage item) {
			return new PackageResponse(item.getId(), item.getCode(), item.getName(),
					item.getDescription(), item.getPrice(), item.getEstimatedMinutes(), item.isActive());
		}
	}
}
