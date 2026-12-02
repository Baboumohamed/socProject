package tn.enicar.soc.rest_service.booking;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import tn.enicar.soc.rest_service.user.UserAccount;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

	private final BookingService bookings;

	public BookingController(BookingService bookings) {
		this.bookings = bookings;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('BUYER')")
	public BookingResponse create(@AuthenticationPrincipal UserAccount buyer,
			@Valid @RequestBody BookingRequest request) {
		return bookings.create(buyer, request.vehicleId(), request.listingId(), request.packageId(),
				request.garageId(), request.preferredAt());
	}

	@GetMapping
	@PreAuthorize("hasRole('BUYER')")
	public List<BookingResponse> list(@AuthenticationPrincipal UserAccount buyer) {
		return bookings.listFor(buyer);
	}

	@PostMapping("/{id}/cancel")
	@PreAuthorize("hasRole('BUYER')")
	public BookingResponse cancel(@AuthenticationPrincipal UserAccount buyer, @PathVariable Long id) {
		return bookings.cancel(buyer, id);
	}

	public record BookingRequest(
			@Positive Long vehicleId,
			@Positive Long listingId,
			@NotNull @Positive Long packageId,
			@NotNull @Positive Long garageId,
			@NotNull OffsetDateTime preferredAt) {
		@jakarta.validation.constraints.AssertTrue
		public boolean isVehicleSelectionValid() {
			return (vehicleId == null) != (listingId == null);
		}
	}

}
