package tn.enicar.soc.rest_service.booking;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import tn.enicar.soc.rest_service.user.UserAccount;

@RestController
@RequestMapping("/api/garage/bookings")
@PreAuthorize("hasRole('GARAGE')")
public class GarageBookingController {

	private final BookingService bookings;

	public GarageBookingController(BookingService bookings) {
		this.bookings = bookings;
	}

	@GetMapping
	public List<BookingResponse> list(@AuthenticationPrincipal UserAccount garageAccount) {
		return bookings.listForGarage(garageAccount);
	}

	@PostMapping("/{id}/assign")
	public BookingResponse assign(@AuthenticationPrincipal UserAccount garageAccount, @PathVariable Long id,
			@RequestHeader(value = "If-Match", required = false) String ifMatch,
			@Valid @RequestBody(required = false) AssignRequest request) {
		String mechanic = request == null ? null : request.mechanicName();
		String notes = request == null ? null : request.notes();
		return bookings.assignAsGarage(garageAccount, id, mechanic, notes, ifMatch);
	}

	@PostMapping("/{id}/accept")
	public BookingResponse accept(@AuthenticationPrincipal UserAccount garageAccount, @PathVariable Long id,
			@RequestHeader(value = "If-Match", required = false) String ifMatch,
			@RequestBody(required = false) BookingController.ReasonRequest request) {
		return bookings.respondAsGarage(garageAccount, id, true, request == null ? null : request.reason(), ifMatch);
	}

	@PostMapping("/{id}/reject")
	public BookingResponse reject(@AuthenticationPrincipal UserAccount garageAccount, @PathVariable Long id,
			@RequestHeader(value = "If-Match", required = false) String ifMatch,
			@RequestBody(required = false) BookingController.ReasonRequest request) {
		return bookings.respondAsGarage(garageAccount, id, false, request == null ? null : request.reason(), ifMatch);
	}

	@PostMapping("/{id}/start")
	public BookingResponse start(@AuthenticationPrincipal UserAccount garageAccount, @PathVariable Long id,
			@RequestHeader(value = "If-Match", required = false) String ifMatch) {
		return bookings.startInspection(garageAccount, id, ifMatch);
	}

	@PostMapping("/{id}/complete")
	public BookingResponse complete(@AuthenticationPrincipal UserAccount garageAccount, @PathVariable Long id,
			@RequestHeader(value = "If-Match", required = false) String ifMatch) {
		return bookings.completeInspection(garageAccount, id, ifMatch);
	}

	public record AssignRequest(@Size(max = 120) String mechanicName, @Size(max = 500) String notes) {
	}
}
