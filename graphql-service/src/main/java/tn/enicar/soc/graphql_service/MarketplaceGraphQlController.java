package tn.enicar.soc.graphql_service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.BatchMapping;
import org.springframework.graphql.data.method.annotation.ContextValue;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import tn.enicar.soc.graphql_service.MarketplaceRestClient.AnalyticsSummary;
import tn.enicar.soc.graphql_service.MarketplaceRestClient.BookingResponse;
import tn.enicar.soc.graphql_service.MarketplaceRestClient.GarageProfile;
import tn.enicar.soc.graphql_service.MarketplaceRestClient.GarageResponse;
import tn.enicar.soc.graphql_service.MarketplaceRestClient.InquiryResponse;
import tn.enicar.soc.graphql_service.MarketplaceRestClient.InspectionRequestInput;
import tn.enicar.soc.graphql_service.MarketplaceRestClient.Listing;
import tn.enicar.soc.graphql_service.MarketplaceRestClient.ListingResponse;
import tn.enicar.soc.graphql_service.MarketplaceRestClient.PackageResponse;
import tn.enicar.soc.graphql_service.MarketplaceRestClient.RatingSummary;
import tn.enicar.soc.graphql_service.MarketplaceRestClient.ReportSummary;
import tn.enicar.soc.graphql_service.MarketplaceRestClient.ReviewResponse;
import tn.enicar.soc.graphql_service.MarketplaceRestClient.VehicleSummary;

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

	@QueryMapping
	BuyerDashboard buyerDashboard(@ContextValue(name = "authorization", required = false) String authorization) {
		String auth = MarketplaceRestClient.requireAuthorization(authorization);
		return new BuyerDashboard(
				marketplace.bookings(auth),
				marketplace.buyerInquiries(auth),
				marketplace.vehicles(auth));
	}

	@QueryMapping
	SellerDashboard sellerDashboard(@ContextValue(name = "authorization", required = false) String authorization) {
		String auth = MarketplaceRestClient.requireAuthorization(authorization);
		return new SellerDashboard(
				marketplace.sellerListings(auth).stream().map(ListingResponse::toListing).toList(),
				marketplace.sellerInquiries(auth),
				marketplace.sellerBookings(auth));
	}

	@QueryMapping
	GarageDashboard garageDashboard(@ContextValue(name = "authorization", required = false) String authorization) {
		String auth = MarketplaceRestClient.requireAuthorization(authorization);
		return new GarageDashboard(
				marketplace.myGarage(auth),
				marketplace.garageBookings(auth));
	}

	@QueryMapping
	AdminDashboard adminDashboard(@ContextValue(name = "authorization", required = false) String authorization) {
		String auth = MarketplaceRestClient.requireAuthorization(authorization);
		return new AdminDashboard(
				marketplace.adminAnalytics(auth),
				marketplace.pendingGarages(auth));
	}

	@QueryMapping
	VehicleHistory vehicleHistory(@Argument Long vehicleId,
			@ContextValue(name = "authorization", required = false) String authorization) {
		String auth = MarketplaceRestClient.requireAuthorization(authorization);
		return new VehicleHistory(
				marketplace.vehicle(auth, vehicleId),
				marketplace.vehicleReports(auth, vehicleId));
	}

	@BatchMapping(typeName = "Booking", field = "report")
	Map<BookingResponse, ReportSummary> report(List<BookingResponse> bookings) {
		List<Long> ticketIds = bookings.stream().map(BookingResponse::id).distinct().toList();
		Map<Long, ReportSummary> byTicket = marketplace.batchReports(ticketIds).stream()
				.collect(Collectors.toMap(ReportSummary::ticketId, Function.identity(), (a, b) -> a));
		Map<BookingResponse, ReportSummary> result = new LinkedHashMap<>();
		for (BookingResponse b : bookings) {
			result.put(b, byTicket.get(b.id()));
		}
		return result;
	}

	@BatchMapping(typeName = "Garage", field = "ratingSummary")
	Map<GarageResponse, RatingSummary> ratingSummary(List<GarageResponse> garages) {
		List<Long> garageIds = garages.stream().map(GarageResponse::id).distinct().toList();
		Map<Long, RatingSummary> byGarage = marketplace.batchGarageRatings(garageIds).stream()
				.collect(Collectors.toMap(RatingSummary::garageId, Function.identity(), (a, b) -> a));
		Map<GarageResponse, RatingSummary> result = new LinkedHashMap<>();
		for (GarageResponse g : garages) {
			result.put(g, byGarage.getOrDefault(g.id(), new RatingSummary(g.id(), 0.0, 0L)));
		}
		return result;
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

	@MutationMapping
	BookingResponse cancelBooking(@Argument Long id, @Argument String reason,
			@ContextValue(name = "authorization", required = false) String authorization) {
		return marketplace.cancelBooking(MarketplaceRestClient.requireAuthorization(authorization), id, reason);
	}

	@MutationMapping
	InquiryResponse respondInquiry(@Argument Long id, @Argument String status,
			@ContextValue(name = "authorization", required = false) String authorization) {
		return marketplace.respondInquiry(MarketplaceRestClient.requireAuthorization(authorization), id, status);
	}

	@MutationMapping
	ReviewResponse submitReview(@Argument Long ticketId, @Argument int rating, @Argument String comment,
			@ContextValue(name = "authorization", required = false) String authorization) {
		return marketplace.submitReview(MarketplaceRestClient.requireAuthorization(authorization), ticketId, rating, comment);
	}

	record BuyerDashboard(List<BookingResponse> bookings, List<InquiryResponse> inquiries, List<VehicleSummary> vehicles) {}
	record SellerDashboard(List<Listing> listings, List<InquiryResponse> inquiries, List<BookingResponse> bookings) {}
	record GarageDashboard(GarageProfile garage, List<BookingResponse> bookings) {}
	record AdminDashboard(AnalyticsSummary analytics, List<GarageProfile> pendingGarages) {}
	record VehicleHistory(VehicleSummary vehicle, List<ReportSummary> reports) {}
}
