package tn.enicar.soc.graphql_service;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import graphql.GraphqlErrorException;

@Component
public class MarketplaceRestClient {

	private static final Logger logger = LoggerFactory.getLogger(MarketplaceRestClient.class);
	private static final ParameterizedTypeReference<List<ListingResponse>> LISTINGS = new ParameterizedTypeReference<>() {};
	private static final ParameterizedTypeReference<List<PackageResponse>> PACKAGES = new ParameterizedTypeReference<>() {};
	private static final ParameterizedTypeReference<List<GarageResponse>> GARAGES = new ParameterizedTypeReference<>() {};
	private static final ParameterizedTypeReference<List<BookingResponse>> BOOKINGS = new ParameterizedTypeReference<>() {};
	private static final ParameterizedTypeReference<List<InquiryResponse>> INQUIRIES = new ParameterizedTypeReference<>() {};
	private static final ParameterizedTypeReference<List<VehicleSummary>> VEHICLES = new ParameterizedTypeReference<>() {};
	private static final ParameterizedTypeReference<List<GarageProfile>> GARAGE_PROFILES = new ParameterizedTypeReference<>() {};
	private static final ParameterizedTypeReference<List<ReportSummary>> REPORTS = new ParameterizedTypeReference<>() {};
	private static final ParameterizedTypeReference<List<RatingSummary>> RATINGS = new ParameterizedTypeReference<>() {};

	private final RestClient restClient;
	private final String internalToken;

	MarketplaceRestClient(RestClient.Builder builder, String baseUrl) {
		this(builder, baseUrl, "dev-internal-token-2026");
	}

	@Autowired
	MarketplaceRestClient(RestClient.Builder builder,
			@Value("${marketplace.rest.base-url}") String baseUrl,
			@Value("${autoinspect.internal-token:dev-internal-token-2026}") String internalToken) {
		this.restClient = builder.baseUrl(baseUrl).build();
		this.internalToken = internalToken;
	}

	List<ListingResponse> listings() {
		return call(() -> restClient.get().uri("/api/listings").retrieve().body(LISTINGS));
	}

	List<ListingResponse> sellerListings(String authorization) {
		return call(() -> restClient.get().uri("/api/seller/listings").header("Authorization", authorization)
				.retrieve().body(LISTINGS));
	}

	List<PackageResponse> packages() {
		return call(() -> restClient.get().uri("/api/packages").retrieve().body(PACKAGES));
	}

	List<GarageResponse> nearbyGarages(double latitude, double longitude, double radiusKm) {
		return call(() -> restClient.get().uri(uri -> uri.path("/api/garages/nearby")
				.queryParam("latitude", latitude).queryParam("longitude", longitude)
				.queryParam("radiusKm", radiusKm).build()).retrieve().body(GARAGES));
	}

	List<BookingResponse> bookings(String authorization) {
		return call(() -> restClient.get().uri("/api/bookings").header("Authorization", authorization)
				.retrieve().body(BOOKINGS));
	}

	List<BookingResponse> sellerBookings(String authorization) {
		return call(() -> restClient.get().uri("/api/seller/bookings").header("Authorization", authorization)
				.retrieve().body(BOOKINGS));
	}

	List<BookingResponse> garageBookings(String authorization) {
		return call(() -> restClient.get().uri("/api/garage/bookings").header("Authorization", authorization)
				.retrieve().body(BOOKINGS));
	}

	GarageProfile myGarage(String authorization) {
		try {
			return restClient.get().uri("/api/garages/mine").header("Authorization", authorization)
					.retrieve().body(GarageProfile.class);
		} catch (RestClientResponseException ex) {
			if (ex.getStatusCode().value() == 404) return null;
			throw graphqlError("Marketplace request failed", "UPSTREAM_ERROR", ex.getStatusCode().value());
		}
	}

	List<GarageProfile> pendingGarages(String authorization) {
		return call(() -> restClient.get().uri("/api/admin/garages/pending").header("Authorization", authorization)
				.retrieve().body(GARAGE_PROFILES));
	}

	AnalyticsSummary adminAnalytics(String authorization) {
		return call(() -> restClient.get().uri("/api/admin/analytics").header("Authorization", authorization)
				.retrieve().body(AnalyticsSummary.class));
	}

	List<VehicleSummary> vehicles(String authorization) {
		return call(() -> restClient.get().uri("/api/vehicles").header("Authorization", authorization)
				.retrieve().body(VEHICLES));
	}

	VehicleSummary vehicle(String authorization, long vehicleId) {
		return call(() -> restClient.get().uri("/api/vehicles/{id}", vehicleId).header("Authorization", authorization)
				.retrieve().body(VehicleSummary.class));
	}

	List<ReportSummary> vehicleReports(String authorization, long vehicleId) {
		return call(() -> restClient.get().uri("/api/vehicles/{id}/reports", vehicleId)
				.header("Authorization", authorization).retrieve().body(REPORTS));
	}

	List<InquiryResponse> buyerInquiries(String authorization) {
		return call(() -> restClient.get().uri("/api/inquiries/mine").header("Authorization", authorization)
				.retrieve().body(INQUIRIES));
	}

	List<InquiryResponse> sellerInquiries(String authorization) {
		return call(() -> restClient.get().uri("/api/seller/inquiries").header("Authorization", authorization)
				.retrieve().body(INQUIRIES));
	}

	InquiryResponse contactSeller(String authorization, long listingId, String message) {
		return call(() -> restClient.post().uri("/api/listings/{id}/inquiries", listingId)
				.header("Authorization", authorization).body(new InquiryRequest(message))
				.retrieve().body(InquiryResponse.class));
	}

	BookingResponse requestInspection(String authorization, InspectionRequestInput input) {
		return call(() -> restClient.post().uri("/api/bookings")
				.header("Authorization", authorization)
				.body(new BookingRequest(input.vehicleId(), input.listingId(), input.packageId(),
						input.garageId(), input.preferredAt()))
				.retrieve().body(BookingResponse.class));
	}

	BookingResponse cancelBooking(String authorization, long id, String reason) {
		return call(() -> restClient.post().uri("/api/bookings/{id}/cancel", id)
				.header("Authorization", authorization)
				.body(new ReasonRequest(reason))
				.retrieve().body(BookingResponse.class));
	}

	InquiryResponse respondInquiry(String authorization, long id, String status) {
		return call(() -> restClient.patch().uri("/api/seller/inquiries/{id}", id)
				.header("Authorization", authorization)
				.body(Map.of("status", status))
				.retrieve().body(InquiryResponse.class));
	}

	ReviewResponse submitReview(String authorization, long ticketId, int rating, String comment) {
		return call(() -> restClient.post().uri("/api/bookings/{id}/review", ticketId)
				.header("Authorization", authorization)
				.body(new ReviewRequest(rating, comment))
				.retrieve().body(ReviewResponse.class));
	}

	List<ReportSummary> batchReports(List<Long> ticketIds) {
		if (ticketIds.isEmpty()) return List.of();
		String joined = ticketIds.stream().map(String::valueOf).collect(Collectors.joining(","));
		return call(() -> restClient.get().uri("/api/internal/reports?ticketIds={ids}", joined)
				.header("X-Internal-Token", internalToken)
				.retrieve().body(REPORTS));
	}

	List<RatingSummary> batchGarageRatings(List<Long> garageIds) {
		if (garageIds.isEmpty()) return List.of();
		String joined = garageIds.stream().map(String::valueOf).collect(Collectors.joining(","));
		return call(() -> restClient.get().uri("/api/internal/reviews/summary?garageIds={ids}", joined)
				.header("X-Internal-Token", internalToken)
				.retrieve().body(RATINGS));
	}

	static String requireAuthorization(String authorization) {
		if (authorization == null || authorization.isBlank()) {
			throw graphqlError("Authorization header is required", "UNAUTHORIZED", 401);
		}
		return authorization;
	}

	private static <T> T call(Supplier<T> request) {
		try {
			return request.get();
		} catch (RestClientResponseException exception) {
			logger.warn("Marketplace REST service returned HTTP {}", exception.getStatusCode().value());
			throw graphqlError("Marketplace request failed", "UPSTREAM_ERROR", exception.getStatusCode().value());
		} catch (RestClientException exception) {
			logger.error("Could not reach marketplace REST service", exception);
			throw graphqlError("Marketplace service is unavailable", "UPSTREAM_UNAVAILABLE", 502);
		}
	}

	private static GraphqlErrorException graphqlError(String message, String code, int status) {
		return GraphqlErrorException.newErrorException()
				.message(message)
				.extensions(Map.of("code", code, "status", status))
				.build();
	}

	public record ListingResponse(Long id, Long vehicleId, String make, String model, int year, int mileage,
			String fuelType, String transmission, String location, double latitude, double longitude,
			double askingPrice, String currency, String description, String status, String createdAt) {
		Listing toListing() {
			return new Listing(id, new Car(vehicleId, make, model, year, mileage, fuelType, transmission,
					location, latitude, longitude), askingPrice, currency, description, status, createdAt);
		}
	}

	public record Listing(Long id, Car car, double askingPrice, String currency, String description,
			String status, String createdAt) {}

	public record Car(Long id, String make, String model, int year, int mileage, String fuelType,
			String transmission, String location, double latitude, double longitude) {}

	public record PackageResponse(Long id, String code, String name, String description,
			double price, int estimatedMinutes) {}

	public record GarageResponse(Long id, String name, String address, String phone,
			double latitude, double longitude, double distanceKm) {}

	public record BookingResponse(Long id, Long vehicleId, String make, String model, Long listingId,
			String packageCode, String packageName, Long garageId, String garageName,
			String preferredAt, String status, String createdAt) {}

	public record InquiryResponse(Long id, Long listingId, String make, String model, String message,
			String status, String buyerEmail) {}

	public record VehicleSummary(Long id, String make, String model, int manufacturingYear,
			int mileage, String fuelType, String transmission, String location) {}

	public record GarageProfile(Long id, String name, String address, String phone,
			String status, Double averageRating, Integer reviewCount) {}

	public record AnalyticsSummary(long totalUsers, long totalGarages, long totalVehicles,
			long totalListings, long totalBookings, long submittedReports, long totalReviews,
			double averageRating) {}

	public record ReportSummary(Long id, Long ticketId, Long garageId, Long vehicleId,
			String overallVerdict, String status, Double estimatedRepairCost,
			String summary, String submittedAt) {}

	public record RatingSummary(Long garageId, double averageRating, long reviewCount) {}

	public record ReviewResponse(Long id, Long ticketId, Long garageId, int rating, String comment, String createdAt) {}

	public record InspectionRequestInput(Long vehicleId, Long listingId, Long packageId, Long garageId, String preferredAt) {}

	private record InquiryRequest(String message) {}
	private record ReasonRequest(String reason) {}
	private record ReviewRequest(int rating, String comment) {}
	private record BookingRequest(Long vehicleId, Long listingId, Long packageId, Long garageId, String preferredAt) {}
}
