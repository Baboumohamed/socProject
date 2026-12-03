package tn.enicar.soc.orchestrator_service;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

		// Seller cannot invoke buyer booking workflow
		mvc.perform(post("/api/workflows/bookings")
						.header("Authorization", "Bearer dummy")
						.header("Idempotency-Key", "idem-key-1")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}")
						.with(jwt().jwt(j -> j.subject("11").claim("role", "SELLER"))
								.authorities(() -> "ROLE_SELLER")))
				.andExpect(status().isForbidden());

		// Buyer with same Idempotency-Key gets cached completed execution
		mvc.perform(post("/api/workflows/bookings")
						.header("Authorization", "Bearer dummy")
						.header("Idempotency-Key", "idem-key-1")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}")
						.with(jwt().jwt(j -> j.subject("11").claim("role", "BUYER"))
								.authorities(() -> "ROLE_BUYER")))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value("wf-seeded-1"))
				.andExpect(jsonPath("$.referenceId").value("55"));

		mvc.perform(get("/api/workflows/{id}", "wf-seeded-1")
						.with(jwt().jwt(j -> j.subject("11").claim("role", "BUYER"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("COMPLETED"));

		assertEquals(1, repository.count());
	}
}
