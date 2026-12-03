package tn.enicar.soc.notification_service;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import tools.jackson.databind.ObjectMapper;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:notif-test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=validate",
		"autoinspect.grpc.subscriber.enabled=false",
		"autoinspect.internal-token=test-internal-token"
})
@AutoConfigureMockMvc
class NotificationServiceTests {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private ObjectMapper objectMapper;

	@MockitoBean
	private JwtDecoder jwtDecoder;

	@Test
	void persistsDeduplicatesMarksReadAndIssuesSingleUseStreamTicket() throws Exception {
		// Internal token required
		mvc.perform(post("/api/internal/notifications")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"userId\":7,\"eventId\":\"evt-1\",\"ticketId\":42,\"type\":\"TICKET_SCHEDULED\",\"title\":\"Scheduled\",\"message\":\"Confirmed\"}"))
				.andExpect(status().isForbidden());

		mvc.perform(post("/api/internal/notifications")
						.header("X-Internal-Token", "test-internal-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"userId\":7,\"eventId\":\"evt-1\",\"ticketId\":42,\"type\":\"TICKET_SCHEDULED\",\"title\":\"Scheduled\",\"message\":\"Confirmed\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.created").value(true));

		// Duplicate eventId for same user is deduplicated
		mvc.perform(post("/api/internal/notifications")
						.header("X-Internal-Token", "test-internal-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"userId\":7,\"eventId\":\"evt-1\",\"ticketId\":42,\"type\":\"TICKET_SCHEDULED\",\"title\":\"Scheduled\",\"message\":\"Confirmed\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.created").value(false));

		MvcResult listRes = mvc.perform(get("/api/notifications")
						.with(jwt().jwt(j -> j.subject("7").claim("role", "BUYER"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.unreadCount").value(1))
				.andExpect(jsonPath("$.items.length()").value(1))
				.andReturn();
		long notifId = objectMapper.readTree(listRes.getResponse().getContentAsString())
				.get("items").get(0).get("id").asLong();

		// Other user cannot mark read
		mvc.perform(post("/api/notifications/{id}/read", notifId)
						.with(jwt().jwt(j -> j.subject("99").claim("role", "BUYER"))))
				.andExpect(status().isNotFound());

		mvc.perform(post("/api/notifications/{id}/read", notifId)
						.with(jwt().jwt(j -> j.subject("7").claim("role", "BUYER"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.read").value(true));

		// Single-use stream ticket
		MvcResult ticketRes = mvc.perform(post("/api/notifications/stream-ticket")
						.with(jwt().jwt(j -> j.subject("7").claim("role", "BUYER"))))
				.andExpect(status().isOk())
				.andReturn();
		String ticket = objectMapper.readTree(ticketRes.getResponse().getContentAsString()).get("ticket").asText();

		mvc.perform(get("/api/notifications/stream").param("ticket", ticket))
				.andExpect(status().isOk());
		mvc.perform(get("/api/notifications/stream").param("ticket", ticket))
				.andExpect(status().isUnauthorized());
	}
}
