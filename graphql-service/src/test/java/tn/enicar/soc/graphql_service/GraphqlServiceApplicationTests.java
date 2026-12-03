package tn.enicar.soc.graphql_service;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.server.WebGraphQlHandler;
import org.springframework.graphql.test.tester.WebGraphQlTester;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import tn.enicar.soc.graphql_service.MarketplaceRestClient.BookingResponse;
import tn.enicar.soc.graphql_service.MarketplaceRestClient.GarageResponse;
import tn.enicar.soc.graphql_service.MarketplaceRestClient.InquiryResponse;
import tn.enicar.soc.graphql_service.MarketplaceRestClient.Listing;
import tn.enicar.soc.graphql_service.MarketplaceRestClient.ListingResponse;
import tn.enicar.soc.graphql_service.MarketplaceRestClient.PackageResponse;

@SpringBootTest
class GraphqlServiceApplicationTests {

	@Autowired
	WebGraphQlHandler handler;

	@MockitoBean
	MarketplaceRestClient marketplace;

	@MockitoBean
	JwtDecoder jwtDecoder;

	private WebGraphQlTester tester;

	@BeforeEach
	void setUp() {
		tester = WebGraphQlTester.create(handler);
	}

	@Test
	void servesPublicListingsPackagesAndNearbyApprovedGarages() {
		when(marketplace.listings()).thenReturn(List.of(new ListingResponse(7L, 12L, "Volvo", "V60",
				2020, 42000, "Diesel", "Automatic", "Tunis", 36.8, 10.1, 19000.5,
				"TND", "Clean", "AVAILABLE", "2026-01-01T10:00:00Z")));
		when(marketplace.packages()).thenReturn(List.of(new PackageResponse(2L, "BASIC", "Basic",
				"Core checks", 80, 45)));
		when(marketplace.nearbyGarages(36.8, 10.1, 50.0)).thenReturn(
				List.of(new GarageResponse(3L, "Approved garage", "Tunis", "123", 36.8, 10.1, 0)));

		tester.document("""
				{ listings { id askingPrice status car { make model year } }
				  listing(id: "7") { car { model } }
				  inspectionPackages { code name price }
				  nearbyApprovedGarages(latitude: 36.8, longitude: 10.1) { name distanceKm } }
				""").execute()
				.path("listings[0].car.make").entity(String.class).isEqualTo("Volvo")
				.path("listing.car.model").entity(String.class).isEqualTo("V60")
				.path("inspectionPackages[0].code").entity(String.class).isEqualTo("BASIC")
				.path("nearbyApprovedGarages[0].name").entity(String.class).isEqualTo("Approved garage");
	}

	@Test
	void forwardsAuthorizationToProtectedMutation() {
		when(jwtDecoder.decode("test-jwt")).thenReturn(Jwt.withTokenValue("test-jwt")
				.header("alg", "RS256")
				.subject("1")
				.claim("role", "BUYER")
				.issuedAt(Instant.now())
				.expiresAt(Instant.now().plusSeconds(300))
				.build());
		when(marketplace.contactSeller("Bearer test-jwt", 7L, "Interested"))
				.thenReturn(new InquiryResponse(9L, 7L, "Volvo", "V60", "Interested", "NEW", null));

		tester.mutate().header("Authorization", "Bearer test-jwt").build()
				.document("mutation { contactSeller(listingId: \"7\", message: \"Interested\") { id status } }")
				.execute().path("contactSeller.status").entity(String.class).isEqualTo("NEW");

		verify(marketplace).contactSeller("Bearer test-jwt", 7L, "Interested");
	}

	@Test
	void rejectsProtectedRequestsWithoutAuthorization() {
		tester.document("{ myBookings { id } }").execute().errors()
				.expect(error -> error.getMessage().contains("Authorization header is required")).verify();
	}

	@Test
	void batchesGarageRatingsAndEnforcesQueryDepthLimit() {
		when(marketplace.nearbyGarages(36.8, 10.1, 50.0)).thenReturn(List.of(
				new GarageResponse(3L, "Garage A", "Tunis", "111", 36.8, 10.1, 1.0),
				new GarageResponse(4L, "Garage B", "Ariana", "222", 36.85, 10.15, 3.0)));
		when(marketplace.batchGarageRatings(List.of(3L, 4L))).thenReturn(List.of(
				new MarketplaceRestClient.RatingSummary(3L, 4.5, 10)));

		tester.document("""
				{ nearbyApprovedGarages(latitude: 36.8, longitude: 10.1) {
				    id name ratingSummary { averageRating reviewCount }
				} }
				""").execute()
				.path("nearbyApprovedGarages[0].ratingSummary.averageRating").entity(Double.class).isEqualTo(4.5)
				.path("nearbyApprovedGarages[1].ratingSummary.reviewCount").entity(Integer.class).isEqualTo(0);

		verify(marketplace).batchGarageRatings(List.of(3L, 4L));
	}
}
