package tn.enicar.soc.rest_service.marketplace;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import tn.enicar.soc.rest_service.user.UserAccount;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api")
public class PurchaseInquiryController {

	private final PurchaseInquiryService inquiries;

	public PurchaseInquiryController(PurchaseInquiryService inquiries) {
		this.inquiries = inquiries;
	}

	@PostMapping("/listings/{listingId}/inquiries")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER')")
	public PurchaseInquiryService.InquiryResponse inquire(@AuthenticationPrincipal UserAccount buyer,
			@PathVariable Long listingId, @Valid @RequestBody InquiryRequest request) {
		return inquiries.inquire(buyer, listingId, request.message());
	}

	@GetMapping("/inquiries/mine")
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER')")
	public List<PurchaseInquiryService.InquiryResponse> mine(@AuthenticationPrincipal UserAccount buyer) {
		return inquiries.buyerInquiries(buyer);
	}

	@GetMapping("/seller/inquiries")
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER')")
	public List<PurchaseInquiryService.InquiryResponse> sellerInquiries(@AuthenticationPrincipal UserAccount seller) {
		return inquiries.sellerInquiries(seller);
	}

	@PatchMapping("/seller/inquiries/{id}")
	@PreAuthorize("hasAnyRole('BUYER', 'SELLER')")
	public PurchaseInquiryService.InquiryResponse review(@AuthenticationPrincipal UserAccount seller,
			@PathVariable Long id, @Valid @RequestBody ReviewInquiry request) {
		return inquiries.review(seller, id, request.status());
	}

	public record InquiryRequest(@NotBlank @Size(max = 1000) String message) {
	}

	public record ReviewInquiry(@NotNull InquiryStatus status) {
	}
}
