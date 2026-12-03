package tn.enicar.soc.rest_service.garage;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import tn.enicar.soc.rest_service.user.UserAccount;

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

	@GetMapping("/garages/{id}/slots")
	public List<GarageService.AvailableSlotDto> slots(
			@PathVariable Long id,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
			@RequestParam(required = false) Long packageId) {
		return garages.getAvailableSlots(id, date, packageId);
	}

	@PostMapping("/garages/applications")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('GARAGE')")
	public GarageResponse apply(@AuthenticationPrincipal UserAccount account,
			@Valid @RequestBody GarageApplicationRequest request) {
		return garages.apply(account, request.name(), request.address(), request.phone(),
				request.latitude(), request.longitude(), request.businessRegNumber(),
				request.servicesOffered(), request.equipmentInfo(), request.workingHours());
	}

	@GetMapping("/garages/mine")
	@PreAuthorize("hasRole('GARAGE')")
	public ResponseEntity<GarageResponse> mine(@AuthenticationPrincipal UserAccount account) {
		return garages.mine(account).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
	}

	@PutMapping("/garages/mine")
	@PreAuthorize("hasRole('GARAGE')")
	public GarageResponse updateMine(@AuthenticationPrincipal UserAccount account,
			@Valid @RequestBody GarageApplicationRequest request) {
		return garages.updateProfile(account, request.name(), request.address(), request.phone(),
				request.latitude(), request.longitude(), request.businessRegNumber(),
				request.servicesOffered(), request.equipmentInfo(), request.workingHours());
	}

	@PostMapping("/garages/mine/documents")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('GARAGE')")
	public GarageResponse.GarageDocumentDto addDocument(@AuthenticationPrincipal UserAccount account,
			@Valid @RequestBody GarageDocumentRequest request) {
		return garages.addDocument(account, request.documentId(), request.docType());
	}

	@DeleteMapping("/garages/mine/documents/{documentId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("hasRole('GARAGE')")
	public void removeDocument(@AuthenticationPrincipal UserAccount account, @PathVariable String documentId) {
		garages.removeDocument(account, documentId);
	}

	@GetMapping("/garages/mine/availability")
	@PreAuthorize("hasRole('GARAGE')")
	public List<GarageService.ScheduleSlotDto> getAvailability(@AuthenticationPrincipal UserAccount account) {
		return garages.getSchedule(account);
	}

	@PutMapping("/garages/mine/availability")
	@PreAuthorize("hasRole('GARAGE')")
	public List<GarageService.ScheduleSlotDto> updateAvailability(@AuthenticationPrincipal UserAccount account,
			@Valid @RequestBody AvailabilityUpdateRequest request) {
		List<GarageService.ScheduleSlotDto> items = request.schedules().stream()
				.map(s -> new GarageService.ScheduleSlotDto(s.dayOfWeek(), s.startTime(), s.endTime(),
						s.slotDurationMinutes() == null ? 60 : s.slotDurationMinutes(),
						s.active() == null || s.active()))
				.toList();
		return garages.replaceSchedule(account, items);
	}

	@GetMapping("/garages/mine/exceptions")
	@PreAuthorize("hasRole('GARAGE')")
	public List<GarageService.ExceptionDto> getExceptions(@AuthenticationPrincipal UserAccount account) {
		return garages.getExceptions(account);
	}

	@PostMapping("/garages/mine/exceptions")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('GARAGE')")
	public GarageService.ExceptionDto addException(@AuthenticationPrincipal UserAccount account,
			@Valid @RequestBody AvailabilityExceptionRequest request) {
		return garages.addException(account, request.exceptionDate(), request.closed(),
				request.startTime(), request.endTime(), request.reason());
	}

	@DeleteMapping("/garages/mine/exceptions/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("hasRole('GARAGE')")
	public void deleteException(@AuthenticationPrincipal UserAccount account, @PathVariable Long id) {
		garages.deleteException(account, id);
	}

	@GetMapping("/admin/garages")
	@PreAuthorize("hasRole('ADMIN')")
	public List<GarageResponse> listAll(@RequestParam(required = false) GarageStatus status) {
		return garages.listAll(status);
	}

	@GetMapping("/admin/garages/pending")
	@PreAuthorize("hasRole('ADMIN')")
	public List<GarageResponse> pending() {
		return garages.pending();
	}

	@PatchMapping("/admin/garages/{id}/status")
	@PreAuthorize("hasRole('ADMIN')")
	public GarageResponse review(@AuthenticationPrincipal UserAccount admin, @PathVariable Long id,
			@Valid @RequestBody GarageReviewRequest request) {
		return garages.review(admin, id, request.status(), request.reviewNotes());
	}

	public record GarageApplicationRequest(
			@NotBlank @Size(max = 120) String name,
			@NotBlank @Size(max = 300) String address,
			@NotBlank @Size(max = 30) String phone,
			@DecimalMin("-90.0") @DecimalMax("90.0") double latitude,
			@DecimalMin("-180.0") @DecimalMax("180.0") double longitude,
			@Size(max = 80) String businessRegNumber,
			@Size(max = 500) String servicesOffered,
			@Size(max = 500) String equipmentInfo,
			@Size(max = 300) String workingHours) {
	}

	public record GarageDocumentRequest(
			@NotBlank @Size(max = 64) String documentId,
			@NotBlank @Size(max = 60) String docType) {
	}

	public record ScheduleItemRequest(
			@Min(1) @Max(7) short dayOfWeek,
			@NotNull LocalTime startTime,
			@NotNull LocalTime endTime,
			@Min(15) @Max(240) Integer slotDurationMinutes,
			Boolean active) {
	}

	public record AvailabilityUpdateRequest(@NotEmpty @Valid List<ScheduleItemRequest> schedules) {
	}

	public record AvailabilityExceptionRequest(
			@NotNull LocalDate exceptionDate,
			boolean closed,
			LocalTime startTime,
			LocalTime endTime,
			@Size(max = 255) String reason) {
	}

	public record GarageReviewRequest(@NotNull GarageStatus status, @Size(max = 1000) String reviewNotes) {
	}
}
