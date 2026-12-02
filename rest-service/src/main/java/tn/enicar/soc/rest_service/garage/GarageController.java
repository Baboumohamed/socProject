package tn.enicar.soc.rest_service.garage;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import tn.enicar.soc.rest_service.user.UserAccount;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api")
public class GarageController {

	private final GarageService garages;

	public GarageController(GarageService garages) {
		this.garages = garages;
	}

	@GetMapping("/garages/nearby")
	public List<GarageService.NearbyGarageResponse> nearby(
			@RequestParam @DecimalMin("-90.0") @DecimalMax("90.0") double latitude,
			@RequestParam @DecimalMin("-180.0") @DecimalMax("180.0") double longitude,
			@RequestParam(defaultValue = "50") @Positive double radiusKm) {
		return garages.nearby(latitude, longitude, Math.min(radiusKm, 200));
	}

	@PostMapping("/garages/applications")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('GARAGE')")
	public GarageResponse apply(@AuthenticationPrincipal UserAccount account,
			@Valid @RequestBody GarageApplicationRequest request) {
		return garages.apply(account, request.name(), request.address(), request.phone(),
				request.latitude(), request.longitude());
	}

	@GetMapping("/garages/mine")
	@PreAuthorize("hasRole('GARAGE')")
	public ResponseEntity<GarageResponse> mine(@AuthenticationPrincipal UserAccount account) {
		return garages.mine(account).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
	}

	@GetMapping("/admin/garages/pending")
	@PreAuthorize("hasRole('ADMIN')")
	public List<GarageResponse> pending() {
		return garages.pending();
	}

	@PatchMapping("/admin/garages/{id}/status")
	@PreAuthorize("hasRole('ADMIN')")
	public GarageResponse review(@PathVariable Long id, @Valid @RequestBody GarageReviewRequest request) {
		return garages.review(id, request.status());
	}

	public record GarageApplicationRequest(
			@NotBlank @Size(max = 120) String name,
			@NotBlank @Size(max = 300) String address,
			@NotBlank @Size(max = 30) String phone,
			@DecimalMin("-90.0") @DecimalMax("90.0") double latitude,
			@DecimalMin("-180.0") @DecimalMax("180.0") double longitude) {
	}

	public record GarageReviewRequest(@NotNull GarageStatus status) {
	}
}
