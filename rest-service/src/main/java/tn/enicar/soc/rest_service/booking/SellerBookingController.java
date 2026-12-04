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

import tn.enicar.soc.rest_service.user.UserAccount;

@RestController
@RequestMapping("/api/seller/bookings")
@PreAuthorize("hasAnyRole('BUYER', 'SELLER')")
public class SellerBookingController {

	private final BookingService bookings;

	public SellerBookingController(BookingService bookings) {
		this.bookings = bookings;
	}

	@GetMapping
	public List<BookingResponse> list(@AuthenticationPrincipal UserAccount seller) {
		return bookings.listForSeller(seller);
	}

	@PostMapping("/{id}/confirm")
	public BookingResponse confirm(@AuthenticationPrincipal UserAccount seller, @PathVariable Long id,
			@RequestHeader(value = "If-Match", required = false) String ifMatch,
			@RequestBody(required = false) BookingController.ReasonRequest request) {
		return bookings.respondAsSeller(seller, id, true, request == null ? null : request.reason(), ifMatch);
	}

	@PostMapping("/{id}/reject")
	public BookingResponse reject(@AuthenticationPrincipal UserAccount seller, @PathVariable Long id,
			@RequestHeader(value = "If-Match", required = false) String ifMatch,
			@RequestBody(required = false) BookingController.ReasonRequest request) {
		return bookings.respondAsSeller(seller, id, false, request == null ? null : request.reason(), ifMatch);
	}
}

