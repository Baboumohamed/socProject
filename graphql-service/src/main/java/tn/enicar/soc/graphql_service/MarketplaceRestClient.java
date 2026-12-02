package tn.enicar.soc.graphql_service;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import graphql.GraphqlErrorException;

@Component
public class MarketplaceRestClient {

	private static final Logger logger = LoggerFactory.getLogger(MarketplaceRestClient.class);
	private static final ParameterizedTypeReference<List<ListingResponse>> LISTINGS = new ParameterizedTypeReference<>() {};
	private static final ParameterizedTypeReference<List<PackageResponse>> PACKAGES = new ParameterizedTypeReference<>() {};
	private static final ParameterizedTypeReference<List<GarageResponse>> GARAGES = new ParameterizedTypeReference<>() {};
	private static final ParameterizedTypeReference<List<BookingResponse>> BOOKINGS = new ParameterizedTypeReference<>() {};
	private static final ParameterizedTypeReference<List<InquiryResponse>> INQUIRIES = new ParameterizedTypeReference<>() {};

	private final RestClient restClient;

	MarketplaceRestClient(RestClient.Builder builder, @Value("${marketplace.rest.base-url}") String baseUrl) {
		this.restClient = builder.baseUrl(baseUrl).build();
	}

	List<ListingResponse> listings() {
		return call(() -> restClient.get().uri("/api/listings").retrieve().body(LISTINGS));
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

	public record InspectionRequestInput(Long vehicleId, Long listingId, Long packageId, Long garageId, String preferredAt) {}

	private record InquiryRequest(String message) {}

	private record BookingRequest(Long vehicleId, Long listingId, Long packageId, Long garageId, String preferredAt) {}
}
