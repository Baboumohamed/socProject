package tn.enicar.soc.rest_service.vehicle;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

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
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import tn.enicar.soc.rest_service.audit.AuditLogService;
import tn.enicar.soc.rest_service.booking.InspectionTicketRepository;
import tn.enicar.soc.rest_service.marketplace.CarListingRepository;
import tn.enicar.soc.rest_service.user.UserAccount;
import tn.enicar.soc.rest_service.user.UserRole;

@RestController
@RequestMapping("/api/vehicles")
public class VehicleController {

	private final VehicleRepository vehicles;
	private final VehicleImageRepository vehicleImages;
	private final CarListingRepository listings;
	private final InspectionTicketRepository tickets;
	private final AuditLogService audit;

	public VehicleController(VehicleRepository vehicles, VehicleImageRepository vehicleImages,
			CarListingRepository listings, InspectionTicketRepository tickets, AuditLogService audit) {
		this.vehicles = vehicles;
		this.vehicleImages = vehicleImages;
		this.listings = listings;
		this.tickets = tickets;
		this.audit = audit;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER')")
	@Transactional
	public VehicleResponse create(@AuthenticationPrincipal UserAccount owner,
			@Valid @RequestBody VehicleRequest request) {
		String reg = request.registrationNumber().trim().toUpperCase(Locale.ROOT);
		if (vehicles.existsByRegistrationNumber(reg)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Registration number already exists");
		}
		Vehicle vehicle = vehicles.save(new Vehicle(
				owner, request.make().trim(), request.model().trim(), request.manufacturingYear(), reg,
				cleanUpper(request.vin()), request.mileage(), request.fuelType().trim(),
				request.transmission().trim(), request.location().trim(), request.latitude(), request.longitude(),
				clean(request.additionalInfo()), clean(request.color()),
				request.ownersCount() == null ? 1 : request.ownersCount(),
				request.accidentFree() == null || request.accidentFree(),
				clean(request.accidentDescription()), clean(request.conditionNotes())));
		audit.record(owner, "VEHICLE_CREATED", "Vehicle", vehicle.getId(), vehicle.getMake() + " " + vehicle.getModel());
		return response(vehicle, List.of());
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER')")
	@Transactional(readOnly = true)
	public List<VehicleResponse> list(@AuthenticationPrincipal UserAccount owner) {
		List<Vehicle> owned = vehicles.findAllByOwner_IdOrderByIdDesc(owner.getId());
		if (owned.isEmpty()) {
			return List.of();
		}
		List<Long> ids = owned.stream().map(Vehicle::getId).toList();
		Map<Long, List<VehicleImageDto>> imgs = vehicleImages.findAllByVehicle_IdInOrderByDisplayOrderAscIdAsc(ids).stream()
				.collect(Collectors.groupingBy(
						img -> img.getVehicle().getId(),
						Collectors.mapping(img -> new VehicleImageDto(img.getDocumentId(), img.getDisplayOrder()), Collectors.toList())));
		return owned.stream()
				.map(v -> response(v, imgs.getOrDefault(v.getId(), List.of())))
				.toList();
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER', 'ADMIN')")
	@Transactional(readOnly = true)
	public VehicleResponse getById(@AuthenticationPrincipal UserAccount caller, @PathVariable Long id) {
		Vehicle vehicle = findAccessibleVehicle(caller, id);
		List<VehicleImageDto> imgs = vehicleImages.findAllByVehicle_IdOrderByDisplayOrderAscIdAsc(vehicle.getId()).stream()
				.map(img -> new VehicleImageDto(img.getDocumentId(), img.getDisplayOrder()))
				.toList();
		return response(vehicle, imgs);
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER')")
	@Transactional
	public VehicleResponse update(@AuthenticationPrincipal UserAccount owner, @PathVariable Long id,
			@Valid @RequestBody VehicleRequest request) {
		Vehicle vehicle = vehicles.findByIdAndOwner_Id(id, owner.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found"));
		String reg = request.registrationNumber().trim().toUpperCase(Locale.ROOT);
		if (vehicles.existsByRegistrationNumberAndIdNot(reg, id)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Registration number already exists");
		}
		vehicle.updateDetails(
				request.make().trim(), request.model().trim(), request.manufacturingYear(), reg,
				cleanUpper(request.vin()), request.mileage(), request.fuelType().trim(),
				request.transmission().trim(), request.location().trim(), request.latitude(), request.longitude(),
				clean(request.additionalInfo()), clean(request.color()),
				request.ownersCount() == null ? vehicle.getOwnersCount() : request.ownersCount(),
				request.accidentFree() == null ? vehicle.isAccidentFree() : request.accidentFree(),
				clean(request.accidentDescription()), clean(request.conditionNotes()));
		audit.record(owner, "VEHICLE_UPDATED", "Vehicle", vehicle.getId(), "Updated vehicle details");
		List<VehicleImageDto> imgs = vehicleImages.findAllByVehicle_IdOrderByDisplayOrderAscIdAsc(vehicle.getId()).stream()
				.map(img -> new VehicleImageDto(img.getDocumentId(), img.getDisplayOrder()))
				.toList();
		return response(vehicle, imgs);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER')")
	@Transactional
	public void delete(@AuthenticationPrincipal UserAccount owner, @PathVariable Long id) {
		Vehicle vehicle = vehicles.findByIdAndOwner_Id(id, owner.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found"));
		if (listings.existsByVehicle_Id(id)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Remove the marketplace listing before deleting this vehicle");
		}
		if (tickets.existsByVehicle_Id(id)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Vehicles with inspection tickets cannot be deleted");
		}
		vehicles.delete(vehicle);
		audit.record(owner, "VEHICLE_DELETED", "Vehicle", id, "Deleted vehicle");
	}

	@GetMapping("/{id}/images")
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER', 'ADMIN')")
	@Transactional(readOnly = true)
	public List<VehicleImageDto> listImages(@AuthenticationPrincipal UserAccount caller, @PathVariable Long id) {
		Vehicle vehicle = findAccessibleVehicle(caller, id);
		return vehicleImages.findAllByVehicle_IdOrderByDisplayOrderAscIdAsc(vehicle.getId()).stream()
				.map(img -> new VehicleImageDto(img.getDocumentId(), img.getDisplayOrder()))
				.toList();
	}

	@PostMapping("/{id}/images")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER')")
	@Transactional
	public VehicleImageDto addImage(@AuthenticationPrincipal UserAccount owner, @PathVariable Long id,
			@Valid @RequestBody VehicleImageRequest request) {
		Vehicle vehicle = vehicles.findByIdAndOwner_Id(id, owner.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found"));
		String docId = request.documentId().trim();
		if (vehicleImages.existsByVehicle_IdAndDocumentId(id, docId)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Document already attached to vehicle");
		}
		VehicleImage saved = vehicleImages.save(new VehicleImage(vehicle, docId,
				request.displayOrder() == null ? 0 : request.displayOrder()));
		return new VehicleImageDto(saved.getDocumentId(), saved.getDisplayOrder());
	}

	@DeleteMapping("/{id}/images/{documentId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER')")
	@Transactional
	public void removeImage(@AuthenticationPrincipal UserAccount owner, @PathVariable Long id,
			@PathVariable String documentId) {
		vehicles.findByIdAndOwner_Id(id, owner.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found"));
		VehicleImage img = vehicleImages.findByVehicle_IdAndDocumentId(id, documentId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Image link not found"));
		vehicleImages.delete(img);
	}

	private Vehicle findAccessibleVehicle(UserAccount caller, Long id) {
		Vehicle vehicle = vehicles.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found"));
		if (caller.getRole() != UserRole.ADMIN && !vehicle.getOwner().getId().equals(caller.getId())) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found");
		}
		return vehicle;
	}

	private static String clean(String v) {
		return (v == null || v.isBlank()) ? null : v.trim();
	}

	private static String cleanUpper(String v) {
		return (v == null || v.isBlank()) ? null : v.trim().toUpperCase(Locale.ROOT);
	}

	private static VehicleResponse response(Vehicle vehicle, List<VehicleImageDto> images) {
		return new VehicleResponse(vehicle.getId(), vehicle.getMake(), vehicle.getModel(),
				vehicle.getManufacturingYear(), vehicle.getRegistrationNumber(), vehicle.getVin(),
				vehicle.getMileage(), vehicle.getFuelType(), vehicle.getTransmission(), vehicle.getLocation(),
				vehicle.getLatitude(), vehicle.getLongitude(), vehicle.getAdditionalInfo(),
				vehicle.getColor(), vehicle.getOwnersCount(), vehicle.isAccidentFree(),
				vehicle.getAccidentDescription(), vehicle.getConditionNotes(), images);
	}

	public record VehicleRequest(
			@NotBlank @Size(max = 80) String make,
			@NotBlank @Size(max = 80) String model,
			@Min(1886) @Max(2100) int manufacturingYear,
			@NotBlank @Size(max = 20) String registrationNumber,
			@Pattern(regexp = "(?i)^$|^[A-HJ-NPR-Z0-9]{17}$") String vin,
			@PositiveOrZero int mileage,
			@NotBlank @Size(max = 30) String fuelType,
			@NotBlank @Size(max = 30) String transmission,
			@NotBlank @Size(max = 300) String location,
			@DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
			@DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
			@Size(max = 1000) String additionalInfo,
			@Size(max = 40) String color,
			@Min(1) @Max(50) Integer ownersCount,
			Boolean accidentFree,
			@Size(max = 1000) String accidentDescription,
			@Size(max = 1000) String conditionNotes) {
	}

	public record VehicleImageRequest(
			@NotBlank @Size(max = 64) String documentId,
			Integer displayOrder) {
	}

	public record VehicleImageDto(String documentId, int displayOrder) {
	}

	public record VehicleResponse(Long id, String make, String model, int manufacturingYear,
			String registrationNumber, String vin, int mileage, String fuelType,
			String transmission, String location, Double latitude, Double longitude,
			String additionalInfo, String color, int ownersCount, boolean accidentFree,
			String accidentDescription, String conditionNotes, List<VehicleImageDto> images) {
	}
}
