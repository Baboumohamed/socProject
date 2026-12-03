package tn.enicar.soc.rest_service;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import tn.enicar.soc.rest_service.booking.InspectionEventPublisher;
import tn.enicar.soc.rest_service.garage.GarageVerificationClient;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:rest-stage4-test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=validate",
		"AUTOINSPECT_ADMIN_EMAIL=admin@example.test",
		"AUTOINSPECT_ADMIN_PASSWORD=test-admin-password-2026",
		"AUTOINSPECT_SOAP_API_KEY=test-soap-key",
		"AUTOINSPECT_INTERNAL_TOKEN=test-internal-token"
})
@AutoConfigureMockMvc
class Stage4DomainTests {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private ObjectMapper objectMapper;

	@MockitoBean
	private GarageVerificationClient garageVerification;

	@MockitoBean
	private InspectionEventPublisher inspectionEvents;

	@Test
	void fullInspectionReportImmutabilityPdfReviewAndAnalyticsFlow() throws Exception {
		String pass = "inspection-password-2026";
		String buyerEmail = UUID.randomUUID() + "@example.test";
		String garageEmail = UUID.randomUUID() + "@example.test";
		register(buyerEmail, pass, "BUYER");
		register(garageEmail, pass, "GARAGE");
		String buyerJwt = login(buyerEmail, pass);
		String garageJwt = login(garageEmail, pass);
		String adminJwt = login("admin@example.test", "test-admin-password-2026");

		// Create, update, link image to vehicle
		MvcResult vRes = mvc.perform(post("/api/vehicles")
						.header("Authorization", "Bearer " + buyerJwt)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"make":"Ford","model":"Focus","manufacturingYear":2019,
								"registrationNumber":"F%s","vin":null,"mileage":52000,
								"fuelType":"Petrol","transmission":"Manual","location":"Tunis",
								"latitude":36.8,"longitude":10.1}
								""".formatted(UUID.randomUUID().toString().substring(0, 10))))
				.andExpect(status().isCreated())
				.andReturn();
		long vehicleId = objectMapper.readTree(vRes.getResponse().getContentAsString()).get("id").asLong();

		mvc.perform(put("/api/vehicles/{id}", vehicleId)
						.header("Authorization", "Bearer " + buyerJwt)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"make":"Ford","model":"Focus Titanium","manufacturingYear":2019,
								"registrationNumber":"F%s","vin":null,"mileage":53000,
								"fuelType":"Petrol","transmission":"Manual","location":"Tunis",
								"latitude":36.8,"longitude":10.1,"additionalInfo":"New brakes"}
								""".formatted(UUID.randomUUID().toString().substring(0, 10))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.model").value("Focus Titanium"));

		mvc.perform(post("/api/vehicles/{id}/images", vehicleId)
						.header("Authorization", "Bearer " + buyerJwt)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"documentId\":\"doc-img-1\",\"displayOrder\":0}"))
				.andExpect(status().isCreated());

		long packageId = objectMapper.readTree(mvc.perform(get("/api/packages"))
				.andReturn().getResponse().getContentAsString()).get(0).get("id").asLong();

		// Garage apply + approve + availability + slots
		MvcResult gRes = mvc.perform(post("/api/garages/applications")
						.header("Authorization", "Bearer " + garageJwt)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Stage4 Garage","address":"Tunis","phone":"71000000",
								"latitude":36.8,"longitude":10.1}
								"""))
				.andExpect(status().isCreated()).andReturn();
		long garageId = objectMapper.readTree(gRes.getResponse().getContentAsString()).get("id").asLong();

		mvc.perform(patch("/api/admin/garages/{id}/status", garageId)
						.header("Authorization", "Bearer " + adminJwt)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"APPROVED\"}"))
				.andExpect(status().isOk());

		LocalDate tomorrow = LocalDate.now().plusDays(1);
		mvc.perform(get("/api/garages/{id}/slots", garageId).param("date", tomorrow.toString()))
				.andExpect(status().isOk());

		// Book with ETag check + assign + accept + start + report draft/submit/immutable/amend/pdf + review
		OffsetDateTime pref = OffsetDateTime.now().plusDays(2);
		MvcResult bRes = mvc.perform(post("/api/bookings")
						.header("Authorization", "Bearer " + buyerJwt)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"vehicleId":%d,"packageId":%d,"garageId":%d,"preferredAt":"%s"}
								""".formatted(vehicleId, packageId, garageId, pref.toString())))
				.andExpect(status().isCreated()).andReturn();
		long ticketId = objectMapper.readTree(bRes.getResponse().getContentAsString()).get("id").asLong();

		mvc.perform(get("/api/bookings/{id}", ticketId).header("Authorization", "Bearer " + buyerJwt))
				.andExpect(status().isOk())
				.andExpect(header().exists("ETag"));

		mvc.perform(post("/api/garage/bookings/{id}/accept", ticketId)
						.header("Authorization", "Bearer " + garageJwt)
						.header("If-Match", "\"v999\""))
				.andExpect(status().isPreconditionFailed());

		mvc.perform(post("/api/garage/bookings/{id}/accept", ticketId)
						.header("Authorization", "Bearer " + garageJwt))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("SCHEDULED"));

		mvc.perform(post("/api/garage/bookings/{id}/start", ticketId)
						.header("Authorization", "Bearer " + garageJwt))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("IN_PROGRESS"));

		mvc.perform(put("/api/bookings/{id}/report", ticketId)
						.header("Authorization", "Bearer " + garageJwt)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"inspectorName":"Karim","overallVerdict":"PASS","summary":"Solid vehicle",
								"findings":[{"categoryCode":"ENGINE","conditionRating":"GOOD","observations":"Smooth idle"}]}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("DRAFT"));

		mvc.perform(post("/api/bookings/{id}/report/submit", ticketId)
						.header("Authorization", "Bearer " + garageJwt))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("SUBMITTED"));

		// Immutability after submit
		mvc.perform(put("/api/bookings/{id}/report", ticketId)
						.header("Authorization", "Bearer " + garageJwt)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"inspectorName":"Karim","overallVerdict":"FAIL","summary":"Changed",
								"findings":[{"categoryCode":"ENGINE","conditionRating":"POOR"}]}
								"""))
				.andExpect(status().isConflict());

		mvc.perform(post("/api/bookings/{id}/report/amendments", ticketId)
						.header("Authorization", "Bearer " + garageJwt)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"reason\":\"Note wiper wear\",\"newVerdict\":\"PASS_WITH_ADVISORIES\",\"changesSummary\":\"Updated verdict\"}"))
				.andExpect(status().isOk());

		MvcResult pdfRes = mvc.perform(get("/api/bookings/{id}/report/pdf", ticketId)
						.header("Authorization", "Bearer " + buyerJwt))
				.andExpect(status().isOk())
				.andReturn();
		byte[] pdfBytes = pdfRes.getResponse().getContentAsByteArray();
		assertTrue(pdfBytes.length > 100 && new String(pdfBytes, 0, 4).equals("%PDF"));

		mvc.perform(post("/api/bookings/{id}/review", ticketId)
						.header("Authorization", "Bearer " + buyerJwt)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"rating\":5,\"comment\":\"Great diagnostic\"}"))
				.andExpect(status().isCreated());

		mvc.perform(post("/api/bookings/{id}/review", ticketId)
						.header("Authorization", "Bearer " + buyerJwt)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"rating\":4}"))
				.andExpect(status().isConflict());

		mvc.perform(get("/api/admin/analytics").header("Authorization", "Bearer " + adminJwt))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.submittedReports").isNumber());

		mvc.perform(get("/api/internal/health").header("X-Internal-Token", "test-internal-token"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"));

		mvc.perform(delete("/api/vehicles/{id}", vehicleId).header("Authorization", "Bearer " + buyerJwt))
				.andExpect(status().isConflict());
	}

	private void register(String email, String password, String role) throws Exception {
		mvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","password":"%s","role":"%s"}
								""".formatted(email, password, role)))
				.andExpect(status().isCreated());
	}

	private String login(String email, String password) throws Exception {
		MvcResult res = mvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","password":"%s"}
								""".formatted(email, password)))
				.andExpect(status().isOk()).andReturn();
		return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
	}
}

