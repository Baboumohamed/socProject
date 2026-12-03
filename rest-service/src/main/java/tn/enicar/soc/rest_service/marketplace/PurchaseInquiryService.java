package tn.enicar.soc.rest_service.marketplace;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tn.enicar.soc.rest_service.user.UserAccount;

@Service
public class PurchaseInquiryService {

	private final PurchaseInquiryRepository inquiries;
	private final CarListingRepository listings;

	public PurchaseInquiryService(PurchaseInquiryRepository inquiries, CarListingRepository listings) {
		this.inquiries = inquiries;
		this.listings = listings;
	}

	@Transactional
	public InquiryResponse inquire(UserAccount buyer, Long listingId, String message) {
		CarListing listing = listings.findById(listingId)
				.filter(item -> item.getStatus() == ListingStatus.AVAILABLE)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Available listing not found"));
		if (listing.getSeller().getId().equals(buyer.getId())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "You cannot inquire about your own listing");
		}
		if (inquiries.existsByBuyer_IdAndListing_Id(buyer.getId(), listingId)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "You already contacted this seller");
		}
		return InquiryResponse.from(inquiries.save(new PurchaseInquiry(buyer, listing, message.trim())), false);
	}

	@Transactional(readOnly = true)
	public List<InquiryResponse> buyerInquiries(UserAccount buyer) {
		return inquiries.findAllByBuyer_IdOrderByCreatedAtDesc(buyer.getId()).stream()
				.map(inquiry -> InquiryResponse.from(inquiry, false)).toList();
	}

	@Transactional(readOnly = true)
	public List<InquiryResponse> sellerInquiries(UserAccount seller) {
		return inquiries.findAllByListing_Vehicle_Owner_IdOrderByCreatedAtDesc(seller.getId()).stream()
				.map(inquiry -> InquiryResponse.from(inquiry, true)).toList();
	}

	@Transactional
	public InquiryResponse review(UserAccount seller, Long inquiryId, InquiryStatus status) {
		if (status != InquiryStatus.ACCEPTED && status != InquiryStatus.DECLINED) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seller response must be accepted or declined");
		}
		PurchaseInquiry inquiry = inquiries.findByIdAndListing_Vehicle_Owner_Id(inquiryId, seller.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inquiry not found"));
		if (inquiry.getStatus() != InquiryStatus.NEW) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Inquiry has already been answered");
		}
		inquiry.setStatus(status);
		if (status == InquiryStatus.ACCEPTED) inquiry.getListing().setStatus(ListingStatus.RESERVED);
		return InquiryResponse.from(inquiry, true);
	}

	public record InquiryResponse(Long id, Long listingId, String make, String model,
			String message, InquiryStatus status, String buyerEmail) {
		static InquiryResponse from(PurchaseInquiry inquiry, boolean revealBuyer) {
			var listing = inquiry.getListing();
			return new InquiryResponse(inquiry.getId(), listing.getId(), listing.getVehicle().getMake(),
					listing.getVehicle().getModel(), inquiry.getMessage(), inquiry.getStatus(),
					revealBuyer ? inquiry.getBuyer().getEmail() : null);
		}
	}
}
