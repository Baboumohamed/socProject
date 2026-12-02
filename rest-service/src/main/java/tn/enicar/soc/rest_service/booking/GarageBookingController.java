package tn.enicar.soc.rest_service.booking;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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

	@PostMapping("/{id}/accept")
	public BookingResponse accept(@AuthenticationPrincipal UserAccount garageAccount, @PathVariable Long id) {
		return bookings.respondAsGarage(garageAccount, id, true);
	}

	@PostMapping("/{id}/reject")
	public BookingResponse reject(@AuthenticationPrincipal UserAccount garageAccount, @PathVariable Long id) {
		return bookings.respondAsGarage(garageAccount, id, false);
	}
}
