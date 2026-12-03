package tn.enicar.soc.orchestrator_service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:orch-test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=validate",
		"autoinspect.orchestrator.reconcile-enabled=false"
})
@AutoConfigureMockMvc
class OrchestratorServiceTests {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private WorkflowExecutionRepository repository;

	@MockitoBean
	private JwtDecoder jwtDecoder;

	@Test
	void enforcesRbacAndIdempotencyKeyLookup() throws Exception {
		WorkflowExecution seeded = new WorkflowExecution(
				"wf-seeded-1", "BOOKING_WORKFLOW", "idem-key-1", 11L, "COMPLETED", "DONE");
		seeded.complete("55", "{\"bookingId\":55}");
		repository.save(seeded);

		when(jwtDecoder.decode("seller-token")).thenReturn(Jwt.withTokenValue("seller-token")
				.header("alg", "RS256").subject("11").claim("role", "SELLER")
				.issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300)).build());
		when(jwtDecoder.decode("buyer-token")).thenReturn(Jwt.withTokenValue("buyer-token")
				.header("alg", "RS256").subject("11").claim("role", "BUYER")
				.issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300)).build());

		// Seller cannot invoke buyer booking workflow
		mvc.perform(post("/api/workflows/bookings")
						.header("Authorization", "Bearer seller-token")
						.header("Idempotency-Key", "idem-key-1")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isForbidden());

		// Buyer with same Idempotency-Key gets cached completed execution
		mvc.perform(post("/api/workflows/bookings")
						.header("Authorization", "Bearer buyer-token")
						.header("Idempotency-Key", "idem-key-1")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value("wf-seeded-1"))
				.andExpect(jsonPath("$.referenceId").value("55"));

		mvc.perform(get("/api/workflows/{id}", "wf-seeded-1")
						.header("Authorization", "Bearer buyer-token"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("COMPLETED"));

		assertEquals(1, repository.count());
	}
}
