package tn.enicar.soc.rest_service.vehicle;

import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import tn.enicar.soc.rest_service.user.UserAccount;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/vehicles")
public class VehicleController {

	private final VehicleRepository vehicles;

	public VehicleController(VehicleRepository vehicles) {
		this.vehicles = vehicles;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER')")
	public VehicleResponse create(@AuthenticationPrincipal UserAccount owner,
			@Valid @RequestBody VehicleRequest request) {
		Vehicle vehicle = vehicles.save(new Vehicle(owner, request.make().trim(), request.model().trim(),
				request.manufacturingYear(), request.registrationNumber().trim().toUpperCase(Locale.ROOT),
				request.vin() == null || request.vin().isBlank() ? null : request.vin().trim().toUpperCase(Locale.ROOT),
				request.mileage(), request.fuelType().trim(), request.transmission().trim(), request.location().trim(),
				request.latitude(), request.longitude()));
		return response(vehicle);
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER')")
	public List<VehicleResponse> list(@AuthenticationPrincipal UserAccount owner) {
		return vehicles.findAllByOwner_IdOrderByIdDesc(owner.getId()).stream().map(VehicleController::response).toList();
	}

	private static VehicleResponse response(Vehicle vehicle) {
		return new VehicleResponse(vehicle.getId(), vehicle.getMake(), vehicle.getModel(),
				vehicle.getManufacturingYear(), vehicle.getRegistrationNumber(), vehicle.getVin(),
				vehicle.getMileage(), vehicle.getFuelType(), vehicle.getTransmission(), vehicle.getLocation(),
				vehicle.getLatitude(), vehicle.getLongitude());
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
			@jakarta.validation.constraints.DecimalMin("-90.0") @jakarta.validation.constraints.DecimalMax("90.0") Double latitude,
			@jakarta.validation.constraints.DecimalMin("-180.0") @jakarta.validation.constraints.DecimalMax("180.0") Double longitude) {
	}

	public record VehicleResponse(Long id, String make, String model, int manufacturingYear,
			String registrationNumber, String vin, int mileage, String fuelType,
			String transmission, String location, Double latitude, Double longitude) {
	}
}
