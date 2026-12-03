package tn.enicar.soc.rest_service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import jakarta.servlet.http.Cookie;
import tn.enicar.soc.rest_service.booking.InspectionEventPublisher;
import tn.enicar.soc.rest_service.booking.InspectionTicket;
import tn.enicar.soc.rest_service.garage.Garage;
import tn.enicar.soc.rest_service.garage.GarageStatus;
import tn.enicar.soc.rest_service.garage.GarageVerificationClient;
import tn.enicar.soc.rest_service.user.UserAccountRepository;
import tn.enicar.soc.rest_service.user.UserRole;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:rest-test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=validate",
		"AUTOINSPECT_ADMIN_EMAIL=admin@example.test",
		"AUTOINSPECT_ADMIN_PASSWORD=test-admin-password-2026",
		"AUTOINSPECT_SOAP_API_KEY=test-soap-key",
		"AUTOINSPECT_INTERNAL_TOKEN=test-internal-token"
})
@AutoConfigureMockMvc
class RestServiceApplicationTests {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private UserAccountRepository users;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@MockitoBean
	private GarageVerificationClient garageVerification;

	@MockitoBean
	private InspectionEventPublisher inspectionEvents;

	@Test
	void contextLoads() {
	}

	@Test
	void publicOpenApiAndJwksAreAvailable() throws Exception {
		mvc.perform(get("/api/docs/openapi")).andExpect(status().isOk())
				.andExpect(jsonPath("$.openapi").exists());
		mvc.perform(get("/api/auth/.well-known/jwks.json")).andExpect(status().isOk())
				.andExpect(jsonPath("$.keys[0].kty").value("RSA"))
				.andExpect(jsonPath("$.keys[0].kid").value("autoinspect-rs256"));
	}

	@Test
	void jwtLoginRefreshRotationReuseDetectionAndRateLimitingWork() throws Exception {
		String email = UUID.randomUUID() + "@example.test";
		String password = "inspection-password-2026";
		register(email, password, UserRole.BUYER);

		MvcResult loginResult = mvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsBytes(new Login(email, password))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").isNotEmpty())
				.andExpect(jsonPath("$.tokenType").value("Bearer"))
				.andExpect(jsonPath("$.refreshToken").isNotEmpty())
				.andExpect(jsonPath("$.user.role").value("BUYER"))
				.andExpect(cookie().httpOnly("autoinspect_refresh", true))
				.andReturn();

		JsonNode loginJson = objectMapper.readTree(loginResult.getResponse().getContentAsString());
		String accessToken = loginJson.get("accessToken").asText();
		String refresh1 = loginJson.get("refreshToken").asText();
		Cookie refreshCookie1 = loginResult.getResponse().getCookie("autoinspect_refresh");

		mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + accessToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(email));

		// Rotate via HttpOnly cookie
		MvcResult refreshResult = mvc.perform(post("/api/auth/refresh").cookie(refreshCookie1))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").isNotEmpty())
				.andExpect(jsonPath("$.refreshToken").isNotEmpty())
				.andReturn();
		String refresh2 = objectMapper.readTree(refreshResult.getResponse().getContentAsString())
				.get("refreshToken").asText();
		assertNotEquals(refresh1, refresh2);

		// Reusing old refresh1 triggers family revocation -> 401 on both refresh1 and refresh2
		mvc.perform(post("/api/auth/refresh")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsBytes(new Refresh(refresh1))))
				.andExpect(status().isUnauthorized());
		mvc.perform(post("/api/auth/refresh")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsBytes(new Refresh(refresh2))))
				.andExpect(status().isUnauthorized());

		// Login rate limiting after 5 failures
		String victim = UUID.randomUUID() + "@example.test";
		register(victim, password, UserRole.BUYER);
		for (int i = 0; i < 5; i++) {
			mvc.perform(post("/api/auth/login")
							.contentType(MediaType.APPLICATION_JSON)
							.content(objectMapper.writeValueAsBytes(new Login(victim, "wrong-password-123"))))
					.andExpect(status().isUnauthorized());
		}
		mvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsBytes(new Login(victim, password))))
				.andExpect(status().isTooManyRequests());
	}

	@Test
	void buyerCanRegisterAndProtectedResourcesRequireJwt() throws Exception {
		mvc.perform(get("/api/packages"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2));
		mvc.perform(get("/api/vehicles")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/internal/health")).andExpect(status().isForbidden());

		String email = UUID.randomUUID() + "@example.test";
		String password = "inspection-password-2026";
		register(email, password, UserRole.BUYER);

		var savedAccount = users.findByEmail(email).orElseThrow();
		assertNotEquals(password, savedAccount.getPassword());
		assertTrue(passwordEncoder.matches(password, savedAccount.getPassword()));

		String buyerJwt = login(email, password);
		mvc.perform(get("/api/vehicles").header("Authorization", "Bearer " + buyerJwt))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));
		mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + buyerJwt))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.role").value("BUYER"));

		mvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"new-admin@example.test","password":"inspection-password-2026",
								"role":"ADMIN"}
								"""))
				.andExpect(status().isBadRequest());

		MvcResult vehicleResult = mvc.perform(post("/api/vehicles")
						.header("Authorization", "Bearer " + buyerJwt)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"make":"Toyota","model":"Corolla","manufacturingYear":2020,
								"registrationNumber":"T%s","vin":null,"mileage":45000,
								"fuelType":"Petrol","transmission":"Automatic","location":"Tunis",
								"latitude":36.8,"longitude":10.1}
								""".formatted(UUID.randomUUID().toString().substring(0, 12))))
				.andExpect(status().isCreated())
				.andReturn();
		long vehicleId = objectMapper.readTree(vehicleResult.getResponse().getContentAsString()).get("id").asLong();
		long packageId = objectMapper.readTree(mvc.perform(get("/api/packages"))
				.andReturn().getResponse().getContentAsString()).get(0).get("id").asLong();

		String garageEmail = UUID.randomUUID() + "@example.test";
		register(garageEmail, password, UserRole.GARAGE);
		String garageJwt = login(garageEmail, password);
		String adminJwt = login("admin@example.test", "test-admin-password-2026");

		MvcResult garageResult = mvc.perform(post("/api/garages/applications")
						.header("Authorization", "Bearer " + garageJwt)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Verified Test Garage","address":"Tunis","phone":"12345678",
								"latitude":36.8,"longitude":10.1}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("PENDING"))
				.andReturn();
		long garageId = objectMapper.readTree(garageResult.getResponse().getContentAsString()).get("id").asLong();

		mvc.perform(get("/api/garages/mine").header("Authorization", "Bearer " + garageJwt))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("PENDING"));
		verify(garageVerification).register(any(Garage.class), eq(GarageStatus.PENDING), eq("Application submitted"));

		mvc.perform(get("/api/garages/nearby").param("latitude", "36.8").param("longitude", "10.1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));

		mvc.perform(get("/api/admin/garages/pending").header("Authorization", "Bearer " + adminJwt))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1));
		mvc.perform(patch("/api/admin/garages/{id}/status", garageId)
						.header("Authorization", "Bearer " + adminJwt)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"APPROVED\"}"))
				.andExpect(status().isOk());
		verify(garageVerification).update(any(Garage.class), eq(GarageStatus.APPROVED), eq("Administrator review"));

		mvc.perform(get("/api/garages/mine").header("Authorization", "Bearer " + garageJwt))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("APPROVED"));
		mvc.perform(get("/api/garages/nearby").param("latitude", "36.8").param("longitude", "10.1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].name").value("Verified Test Garage"));

		OffsetDateTime preferredAt = OffsetDateTime.now().plusDays(1);
		MvcResult bookingResult = mvc.perform(post("/api/bookings")
						.header("Authorization", "Bearer " + buyerJwt)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsBytes(new Booking(vehicleId, null, packageId, garageId,
								preferredAt.plusMinutes(1)))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("PENDING_ASSIGNMENT"))
				.andReturn();
		long bookingId = objectMapper.readTree(bookingResult.getResponse().getContentAsString()).get("id").asLong();

		mvc.perform(post("/api/bookings")
						.header("Authorization", "Bearer " + buyerJwt)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsBytes(new Booking(vehicleId, null, packageId, garageId,
								preferredAt))))
				.andExpect(status().isConflict());

		mvc.perform(get("/api/garage/bookings").header("Authorization", "Bearer " + garageJwt))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(bookingId))
				.andExpect(jsonPath("$[0].status").value("PENDING_ASSIGNMENT"));
		mvc.perform(post("/api/garage/bookings/{id}/accept", bookingId)
						.header("Authorization", "Bearer " + garageJwt))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("SCHEDULED"));
		mvc.perform(post("/api/bookings/{id}/cancel", bookingId)
						.header("Authorization", "Bearer " + buyerJwt))
				.andExpect(status().isConflict());

		MvcResult cancellableBooking = mvc.perform(post("/api/bookings")
						.header("Authorization", "Bearer " + buyerJwt)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsBytes(new Booking(vehicleId, null, packageId, garageId,
								OffsetDateTime.now().plusDays(2)))))
				.andExpect(status().isCreated())
				.andReturn();
		long cancellableId = objectMapper.readTree(cancellableBooking.getResponse().getContentAsString())
				.get("id").asLong();
		mvc.perform(post("/api/bookings/{id}/cancel", cancellableId)
						.header("Authorization", "Bearer " + buyerJwt))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("CANCELLED"));
		verify(inspectionEvents, times(4)).publish(any(InspectionTicket.class));

		String otherEmail = UUID.randomUUID() + "@example.test";
		register(otherEmail, password, UserRole.BUYER);
		String otherJwt = login(otherEmail, password);
		mvc.perform(get("/api/vehicles").header("Authorization", "Bearer " + otherJwt))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));
		mvc.perform(get("/api/bookings").header("Authorization", "Bearer " + otherJwt))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));
		mvc.perform(post("/api/bookings")
						.header("Authorization", "Bearer " + otherJwt)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsBytes(new Booking(vehicleId, null, packageId, garageId,
								OffsetDateTime.now().plusDays(1)))))
				.andExpect(status().isNotFound());
		mvc.perform(post("/api/bookings")
						.header("Authorization", "Bearer " + buyerJwt)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsBytes(new Booking(vehicleId, null, packageId, garageId,
								OffsetDateTime.now().minusDays(1)))))
				.andExpect(status().isBadRequest());
	}

	@Test
	void sellerCanPublishAndBuyerCanContactWithoutPublicVehicleIdentifiers() throws Exception {
		String password = "inspection-password-2026";
		String sellerEmail = UUID.randomUUID() + "@example.test";
		String buyerEmail = UUID.randomUUID() + "@example.test";
		register(sellerEmail, password, UserRole.SELLER);
		register(buyerEmail, password, UserRole.BUYER);
		String sellerJwt = login(sellerEmail, password);
		String buyerJwt = login(buyerEmail, password);

		MvcResult vehicleResult = mvc.perform(post("/api/vehicles")
						.header("Authorization", "Bearer " + sellerJwt)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"make":"Honda","model":"Civic","manufacturingYear":2021,
								"registrationNumber":"SELLER-PRIVATE","vin":"1HGCM82633A004352",
								"mileage":20000,"fuelType":"Petrol","transmission":"Manual",
								"location":"Tunis","latitude":36.8,"longitude":10.1}
								"""))
				.andExpect(status().isCreated()).andReturn();
		long vehicleId = objectMapper.readTree(vehicleResult.getResponse().getContentAsString()).get("id").asLong();

		MvcResult listingResult = mvc.perform(post("/api/listings")
						.header("Authorization", "Bearer " + sellerJwt)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsBytes(new CreateListing(vehicleId, "12000.00",
								"EUR", "Well maintained"))))
				.andExpect(status().isCreated()).andReturn();
		long listingId = objectMapper.readTree(listingResult.getResponse().getContentAsString()).get("id").asLong();

		mvc.perform(get("/api/listings"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(listingId))
				.andExpect(jsonPath("$[0].registrationNumber").doesNotExist())
				.andExpect(jsonPath("$[0].vin").doesNotExist());

		MvcResult inquiryResult = mvc.perform(post("/api/listings/{id}/inquiries", listingId)
						.header("Authorization", "Bearer " + buyerJwt)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"message\":\"I would like to arrange a visit.\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.buyerEmail").doesNotExist())
				.andReturn();
		long inquiryId = objectMapper.readTree(inquiryResult.getResponse().getContentAsString()).get("id").asLong();

		mvc.perform(patch("/api/seller/inquiries/{id}", inquiryId)
						.header("Authorization", "Bearer " + sellerJwt)
						.contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACCEPTED\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("ACCEPTED"))
				.andExpect(jsonPath("$.buyerEmail").value(buyerEmail));
		mvc.perform(get("/api/listings"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));
	}

	private void register(String email, String password, UserRole role) throws Exception {
		mvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsBytes(new Registration(email, password, role))))
				.andExpect(status().isCreated());
	}

	private String login(String email, String password) throws Exception {
		MvcResult result = mvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsBytes(new Login(email, password))))
				.andExpect(status().isOk())
				.andReturn();
		String token = objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
		assertEquals("Bearer", objectMapper.readTree(result.getResponse().getContentAsString()).get("tokenType").asText());
		return token;
	}

	private record Registration(String email, String password, UserRole role) {}
	private record Login(String email, String password) {}
	private record Refresh(String refreshToken) {}
	private record Booking(Long vehicleId, Long listingId, long packageId, long garageId, OffsetDateTime preferredAt) {}
	private record CreateListing(long vehicleId, String askingPrice, String currency, String description) {}
}
