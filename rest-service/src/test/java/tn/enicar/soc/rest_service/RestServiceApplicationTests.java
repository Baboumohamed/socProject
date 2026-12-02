package tn.enicar.soc.rest_service;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tn.enicar.soc.rest_service.user.UserAccountRepository;
import tn.enicar.soc.rest_service.garage.GarageVerificationClient;
import tn.enicar.soc.rest_service.garage.Garage;
import tn.enicar.soc.rest_service.garage.GarageStatus;
import tn.enicar.soc.rest_service.booking.InspectionEventPublisher;
import tn.enicar.soc.rest_service.booking.InspectionTicket;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:rest-test;DB_CLOSE_DELAY=-1",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"AUTOINSPECT_ADMIN_EMAIL=admin@example.test",
		"AUTOINSPECT_ADMIN_PASSWORD=test-admin-password-2026",
		"AUTOINSPECT_SOAP_API_KEY=test-soap-key"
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
	void publicOpenApiDocumentIsAvailable() throws Exception {
		mvc.perform(get("/api/docs/openapi")).andExpect(status().isOk())
				.andExpect(jsonPath("$.openapi").exists());
	}

	@Test
	void buyerCanRegisterAndProtectedResourcesRequireAuthentication() throws Exception {
		mvc.perform(get("/api/packages"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2));
		mvc.perform(get("/api/vehicles")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());

		String email = UUID.randomUUID() + "@example.test";
		String password = "inspection-password-2026";
		MvcResult csrfResult = mvc.perform(get("/api/auth/csrf"))
				.andExpect(status().isOk())
				.andReturn();
		MockHttpServletResponse csrfResponse = csrfResult.getResponse();
		JsonNode csrf = objectMapper.readTree(csrfResponse.getContentAsString());
		mvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsBytes(new Registration(email, password,
								tn.enicar.soc.rest_service.user.UserRole.BUYER))))
				.andExpect(status().isForbidden());
		mvc.perform(post("/api/auth/register")
						.cookie(csrfResponse.getCookie("XSRF-TOKEN"))
						.header("X-XSRF-TOKEN", csrf.get("token").asText())
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsBytes(new Registration(email, password,
								tn.enicar.soc.rest_service.user.UserRole.BUYER))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.role").value("BUYER"))
				.andExpect(jsonPath("$.password").doesNotExist());

		var savedAccount = users.findByEmail(email).orElseThrow();
		assertNotEquals(password, savedAccount.getPassword());
		assertTrue(passwordEncoder.matches(password, savedAccount.getPassword()));

		String basic = Base64.getEncoder().encodeToString(
				(email + ":" + password).getBytes(StandardCharsets.UTF_8));
		mvc.perform(get("/api/vehicles").header("Authorization", "Basic " + basic))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));
		mvc.perform(get("/api/auth/me").header("Authorization", "Basic " + basic))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.role").value("BUYER"));
		mvc.perform(post("/api/auth/register")
						.cookie(csrfResponse.getCookie("XSRF-TOKEN"))
						.header("X-XSRF-TOKEN", csrf.get("token").asText())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"new-admin@example.test","password":"inspection-password-2026",
								"role":"ADMIN"}
								"""))
				.andExpect(status().isBadRequest());

		MvcResult vehicleResult = mvc.perform(post("/api/vehicles")
						.header("Authorization", "Basic " + basic)
						.cookie(csrfResponse.getCookie("XSRF-TOKEN"))
						.header("X-XSRF-TOKEN", csrf.get("token").asText())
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
		mvc.perform(post("/api/auth/register")
						.cookie(csrfResponse.getCookie("XSRF-TOKEN"))
						.header("X-XSRF-TOKEN", csrf.get("token").asText())
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsBytes(new Registration(garageEmail, password,
								tn.enicar.soc.rest_service.user.UserRole.GARAGE))))
				.andExpect(status().isCreated());
		MvcResult garageResult = mvc.perform(post("/api/garages/applications")
						.header("Authorization", basic(garageEmail, password))
						.cookie(csrfResponse.getCookie("XSRF-TOKEN"))
						.header("X-XSRF-TOKEN", csrf.get("token").asText())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Verified Test Garage","address":"Tunis","phone":"12345678",
								"latitude":36.8,"longitude":10.1}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("PENDING"))
				.andReturn();
		long garageId = objectMapper.readTree(garageResult.getResponse().getContentAsString()).get("id").asLong();
		mvc.perform(get("/api/garages/mine").header("Authorization", basic(garageEmail, password)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("PENDING"));
		verify(garageVerification).register(any(Garage.class), eq(GarageStatus.PENDING), eq("Application submitted"));
		mvc.perform(get("/api/garages/nearby").param("latitude", "36.8").param("longitude", "10.1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));
		mvc.perform(get("/api/admin/garages/pending").header("Authorization",
						basic("admin@example.test", "test-admin-password-2026")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1));
		mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(
						"/api/admin/garages/{id}/status", garageId)
						.header("Authorization", basic("admin@example.test", "test-admin-password-2026"))
						.cookie(csrfResponse.getCookie("XSRF-TOKEN"))
						.header("X-XSRF-TOKEN", csrf.get("token").asText())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"APPROVED\"}"))
				.andExpect(status().isOk());
		verify(garageVerification).update(any(Garage.class), eq(GarageStatus.APPROVED), eq("Administrator review"));
		mvc.perform(get("/api/garages/mine").header("Authorization", basic(garageEmail, password)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("APPROVED"));
		mvc.perform(get("/api/garages/nearby").param("latitude", "36.8").param("longitude", "10.1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].name").value("Verified Test Garage"));

		OffsetDateTime preferredAt = OffsetDateTime.now().plusDays(1);
		MvcResult bookingResult = mvc.perform(post("/api/bookings")
						.header("Authorization", "Basic " + basic)
						.cookie(csrfResponse.getCookie("XSRF-TOKEN"))
						.header("X-XSRF-TOKEN", csrf.get("token").asText())
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsBytes(new Booking(vehicleId, null, packageId, garageId,
								preferredAt.plusMinutes(1)))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("PENDING_ASSIGNMENT"))
				.andReturn();
		long bookingId = objectMapper.readTree(bookingResult.getResponse().getContentAsString()).get("id").asLong();
		mvc.perform(post("/api/bookings")
						.header("Authorization", "Basic " + basic)
						.cookie(csrfResponse.getCookie("XSRF-TOKEN"))
						.header("X-XSRF-TOKEN", csrf.get("token").asText())
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsBytes(new Booking(vehicleId, null, packageId, garageId,
								preferredAt))))
				.andExpect(status().isConflict());
		mvc.perform(get("/api/garage/bookings").header("Authorization", basic(garageEmail, password)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(bookingId))
				.andExpect(jsonPath("$[0].status").value("PENDING_ASSIGNMENT"));
		mvc.perform(post("/api/garage/bookings/{id}/accept", bookingId)
						.header("Authorization", basic(garageEmail, password))
						.cookie(csrfResponse.getCookie("XSRF-TOKEN"))
						.header("X-XSRF-TOKEN", csrf.get("token").asText()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("SCHEDULED"));
		mvc.perform(post("/api/bookings/{id}/cancel", bookingId)
						.header("Authorization", "Basic " + basic)
						.cookie(csrfResponse.getCookie("XSRF-TOKEN"))
						.header("X-XSRF-TOKEN", csrf.get("token").asText()))
				.andExpect(status().isConflict());

		MvcResult cancellableBooking = mvc.perform(post("/api/bookings")
						.header("Authorization", "Basic " + basic)
						.cookie(csrfResponse.getCookie("XSRF-TOKEN"))
						.header("X-XSRF-TOKEN", csrf.get("token").asText())
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsBytes(new Booking(vehicleId, null, packageId, garageId,
								OffsetDateTime.now().plusDays(2)))))
				.andExpect(status().isCreated())
				.andReturn();
		long cancellableId = objectMapper.readTree(cancellableBooking.getResponse().getContentAsString())
				.get("id").asLong();
		mvc.perform(post("/api/bookings/{id}/cancel", cancellableId)
						.header("Authorization", "Basic " + basic)
						.cookie(csrfResponse.getCookie("XSRF-TOKEN"))
						.header("X-XSRF-TOKEN", csrf.get("token").asText()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("CANCELLED"));
		verify(inspectionEvents, times(4)).publish(any(InspectionTicket.class));

		String otherEmail = UUID.randomUUID() + "@example.test";
		mvc.perform(post("/api/auth/register")
						.cookie(csrfResponse.getCookie("XSRF-TOKEN"))
						.header("X-XSRF-TOKEN", csrf.get("token").asText())
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsBytes(new Registration(otherEmail, password,
								tn.enicar.soc.rest_service.user.UserRole.BUYER))))
				.andExpect(status().isCreated());
		String otherBasic = Base64.getEncoder().encodeToString(
				(otherEmail + ":" + password).getBytes(StandardCharsets.UTF_8));
		mvc.perform(get("/api/vehicles").header("Authorization", "Basic " + otherBasic))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));
		mvc.perform(get("/api/bookings").header("Authorization", "Basic " + otherBasic))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));
		mvc.perform(post("/api/bookings")
						.header("Authorization", "Basic " + otherBasic)
						.cookie(csrfResponse.getCookie("XSRF-TOKEN"))
						.header("X-XSRF-TOKEN", csrf.get("token").asText())
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsBytes(new Booking(vehicleId, null, packageId, garageId,
								OffsetDateTime.now().plusDays(1)))))
				.andExpect(status().isNotFound());
		mvc.perform(post("/api/bookings")
						.header("Authorization", "Basic " + basic)
						.cookie(csrfResponse.getCookie("XSRF-TOKEN"))
						.header("X-XSRF-TOKEN", csrf.get("token").asText())
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsBytes(new Booking(vehicleId, null, packageId, garageId,
								OffsetDateTime.now().minusDays(1)))))
				.andExpect(status().isBadRequest());
	}

	@Test
	void sellerCanPublishAndBuyerCanContactWithoutPublicVehicleIdentifiers() throws Exception {
		String password = "inspection-password-2026";
		MockHttpServletResponse csrfResponse = mvc.perform(get("/api/auth/csrf")).andReturn().getResponse();
		JsonNode csrf = objectMapper.readTree(csrfResponse.getContentAsString());
		String token = csrf.get("token").asText();
		String sellerEmail = UUID.randomUUID() + "@example.test";
		String buyerEmail = UUID.randomUUID() + "@example.test";
		mvc.perform(post("/api/auth/register").cookie(csrfResponse.getCookie("XSRF-TOKEN"))
						.header("X-XSRF-TOKEN", token).contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsBytes(new Registration(sellerEmail, password,
								tn.enicar.soc.rest_service.user.UserRole.SELLER))))
				.andExpect(status().isCreated());
		mvc.perform(post("/api/auth/register").cookie(csrfResponse.getCookie("XSRF-TOKEN"))
						.header("X-XSRF-TOKEN", token).contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsBytes(new Registration(buyerEmail, password,
								tn.enicar.soc.rest_service.user.UserRole.BUYER))))
				.andExpect(status().isCreated());
		MvcResult vehicleResult = mvc.perform(post("/api/vehicles")
						.header("Authorization", basic(sellerEmail, password))
						.cookie(csrfResponse.getCookie("XSRF-TOKEN")).header("X-XSRF-TOKEN", token)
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
						.header("Authorization", basic(sellerEmail, password))
						.cookie(csrfResponse.getCookie("XSRF-TOKEN")).header("X-XSRF-TOKEN", token)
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
						.header("Authorization", basic(buyerEmail, password))
						.cookie(csrfResponse.getCookie("XSRF-TOKEN")).header("X-XSRF-TOKEN", token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"message\":\"I would like to arrange a visit.\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.buyerEmail").doesNotExist())
				.andReturn();
		long inquiryId = objectMapper.readTree(inquiryResult.getResponse().getContentAsString()).get("id").asLong();
		mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(
						"/api/seller/inquiries/{id}", inquiryId)
						.header("Authorization", basic(sellerEmail, password))
						.cookie(csrfResponse.getCookie("XSRF-TOKEN")).header("X-XSRF-TOKEN", token)
						.contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACCEPTED\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("ACCEPTED"))
				.andExpect(jsonPath("$.buyerEmail").value(buyerEmail));
		mvc.perform(get("/api/listings"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));
	}

	private static String basic(String email, String password) {
		return "Basic " + Base64.getEncoder().encodeToString(
				(email + ":" + password).getBytes(StandardCharsets.UTF_8));
	}

	private record Registration(String email, String password,
			tn.enicar.soc.rest_service.user.UserRole role) {
	}

	private record Booking(Long vehicleId, Long listingId, long packageId, long garageId,
			OffsetDateTime preferredAt) {
	}

	private record CreateListing(long vehicleId, String askingPrice, String currency, String description) {
	}
}
