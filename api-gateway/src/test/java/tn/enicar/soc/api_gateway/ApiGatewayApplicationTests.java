package tn.enicar.soc.api_gateway;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ApiGatewayApplicationTests {

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private JwtDecoder jwtDecoder;

	@Test
	void unauthenticatedProtectedRouteReturnsUniform401WithCorrelationId() throws Exception {
		mvc.perform(get("/api/vehicles"))
				.andExpect(status().isUnauthorized())
				.andExpect(header().exists("X-Correlation-Id"))
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
				.andExpect(jsonPath("$.path").value("/api/vehicles"))
				.andExpect(jsonPath("$.correlationId").isNotEmpty());
	}

	@Test
	void wrongRoleForAdminRouteReturnsUniform403() throws Exception {
		Jwt buyerJwt = Jwt.withTokenValue("buyer-token")
				.header("alg", "RS256")
				.subject("1")
				.claim("role", "BUYER")
				.claim("email", "buyer@example.test")
				.issuedAt(Instant.now())
				.expiresAt(Instant.now().plusSeconds(300))
				.build();
		when(jwtDecoder.decode("buyer-token")).thenReturn(buyerJwt);

		mvc.perform(get("/api/admin/garages/pending")
						.header("Authorization", "Bearer buyer-token")
						.header("X-Correlation-Id", "corr-123"))
				.andExpect(status().isForbidden())
				.andExpect(header().string("X-Correlation-Id", "corr-123"))
				.andExpect(jsonPath("$.status").value(403))
				.andExpect(jsonPath("$.code").value("FORBIDDEN"))
				.andExpect(jsonPath("$.correlationId").value("corr-123"));
	}

	@Test
	void internalRoutesAreAlwaysBlockedAtGateway() throws Exception {
		Jwt adminJwt = Jwt.withTokenValue("admin-token")
				.header("alg", "RS256")
				.subject("1")
				.claim("role", "ADMIN")
				.issuedAt(Instant.now())
				.expiresAt(Instant.now().plusSeconds(300))
				.build();
		when(jwtDecoder.decode("admin-token")).thenReturn(adminJwt);

		mvc.perform(get("/api/internal/users")
						.header("Authorization", "Bearer admin-token"))
				.andExpect(status().isForbidden());
	}
}
