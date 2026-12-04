package tn.enicar.soc.rest_service.booking;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import tn.enicar.soc.rest_service.user.UserAccount;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

	private final BookingService bookings;

	public BookingController(BookingService bookings) {
		this.bookings = bookings;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER')")
	public BookingResponse create(@AuthenticationPrincipal UserAccount buyer,
			@Valid @RequestBody BookingRequest request) {
		return bookings.create(buyer, request.vehicleId(), request.listingId(), request.packageId(),
				request.garageId(), request.preferredAt());
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER')")
	public List<BookingResponse> list(@AuthenticationPrincipal UserAccount buyer) {
		return bookings.listFor(buyer);
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER', 'GARAGE', 'ADMIN')")
	public ResponseEntity<BookingResponse> getById(@AuthenticationPrincipal UserAccount caller, @PathVariable Long id) {
		BookingResponse resp = bookings.getById(caller, id);
		return ResponseEntity.ok().eTag("\"v" + resp.version() + "\"").body(resp);
	}

	@PostMapping("/{id}/cancel")
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER')")
	public BookingResponse cancel(@AuthenticationPrincipal UserAccount buyer, @PathVariable Long id,
			@RequestHeader(value = "If-Match", required = false) String ifMatch,
			@RequestBody(required = false) ReasonRequest request) {
		return bookings.cancel(buyer, id, request == null ? null : request.reason(), ifMatch);
	}

	@PostMapping("/{id}/reschedule")
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER', 'GARAGE')")
	public BookingResponse reschedule(@AuthenticationPrincipal UserAccount caller, @PathVariable Long id,
			@RequestHeader(value = "If-Match", required = false) String ifMatch,
			@Valid @RequestBody RescheduleRequest request) {
		return bookings.reschedule(caller, id, request.preferredAt(), ifMatch);
	}

	public record BookingRequest(
			@Positive Long vehicleId,
			@Positive Long listingId,
			@NotNull @Positive Long packageId,
			@NotNull @Positive Long garageId,
			@NotNull OffsetDateTime preferredAt) {
		@AssertTrue
		public boolean isVehicleSelectionValid() {
			return (vehicleId == null) != (listingId == null);
		}
	}

	public record RescheduleRequest(@NotNull OffsetDateTime preferredAt) {
	}

	public record ReasonRequest(@Size(max = 500) String reason) {
	}
}
