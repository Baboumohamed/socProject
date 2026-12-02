package tn.enicar.soc.graphql_service;

import java.util.List;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.ContextValue;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import tn.enicar.soc.graphql_service.MarketplaceRestClient.BookingResponse;
import tn.enicar.soc.graphql_service.MarketplaceRestClient.GarageResponse;
import tn.enicar.soc.graphql_service.MarketplaceRestClient.InquiryResponse;
import tn.enicar.soc.graphql_service.MarketplaceRestClient.InspectionRequestInput;
import tn.enicar.soc.graphql_service.MarketplaceRestClient.Listing;
import tn.enicar.soc.graphql_service.MarketplaceRestClient.ListingResponse;
import tn.enicar.soc.graphql_service.MarketplaceRestClient.PackageResponse;

@Controller
class MarketplaceGraphQlController {

	private final MarketplaceRestClient marketplace;

	MarketplaceGraphQlController(MarketplaceRestClient marketplace) {
		this.marketplace = marketplace;
	}

	@QueryMapping
	List<Listing> cars() {
		return listings();
	}

	@QueryMapping
	List<Listing> listings() {
		return marketplace.listings().stream().map(ListingResponse::toListing).toList();
	}

	@QueryMapping
	Listing listing(@Argument Long id) {
		return marketplace.listings().stream().filter(item -> item.id().equals(id))
				.map(ListingResponse::toListing).findFirst().orElse(null);
	}

	@QueryMapping
	List<PackageResponse> inspectionPackages() {
		return marketplace.packages();
	}

	@QueryMapping
	List<GarageResponse> nearbyApprovedGarages(@Argument double latitude,
			@Argument double longitude, @Argument Double radiusKm) {
		return marketplace.nearbyGarages(latitude, longitude, radiusKm == null ? 50 : radiusKm);
	}

	@QueryMapping
	List<BookingResponse> myBookings(@ContextValue(name = "authorization", required = false) String authorization) {
		return marketplace.bookings(MarketplaceRestClient.requireAuthorization(authorization));
	}

	@QueryMapping
	List<InquiryResponse> myInquiries(@ContextValue(name = "authorization", required = false) String authorization) {
		return marketplace.buyerInquiries(MarketplaceRestClient.requireAuthorization(authorization));
	}

	@QueryMapping
	List<InquiryResponse> sellerInquiries(@ContextValue(name = "authorization", required = false) String authorization) {
		return marketplace.sellerInquiries(MarketplaceRestClient.requireAuthorization(authorization));
	}

	@MutationMapping
	InquiryResponse contactSeller(@Argument Long listingId, @Argument String message,
			@ContextValue(name = "authorization", required = false) String authorization) {
		return marketplace.contactSeller(MarketplaceRestClient.requireAuthorization(authorization), listingId, message);
	}

	@MutationMapping
	BookingResponse requestInspection(@Argument InspectionRequestInput input,
			@ContextValue(name = "authorization", required = false) String authorization) {
		return marketplace.requestInspection(MarketplaceRestClient.requireAuthorization(authorization), input);
	}
}
