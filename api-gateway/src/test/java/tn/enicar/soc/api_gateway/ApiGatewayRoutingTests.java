package tn.enicar.soc.api_gateway;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.sun.net.httpserver.HttpServer;

@SpringBootTest(properties = {
		"ORCHESTRATOR_SERVICE_URL=http://127.0.0.1:59999"
})
@AutoConfigureMockMvc
class ApiGatewayRoutingTests {

	private static HttpServer mockDocServer;
	private static HttpServer mockNotifServer;

	@DynamicPropertySource
	static void startMockDownstreams(DynamicPropertyRegistry registry) throws IOException {
		mockDocServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		mockDocServer.createContext("/api/documents/doc-1/download", exchange -> {
			byte[] body = "ok-doc".getBytes(StandardCharsets.UTF_8);
			exchange.sendResponseHeaders(200, body.length);
			exchange.getResponseBody().write(body);
			exchange.close();
		});
		mockDocServer.start();

		mockNotifServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		mockNotifServer.createContext("/api/notifications/stream", exchange -> {
			byte[] body = "event:connected\ndata:{}\n\n".getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().add("Content-Type", "text/event-stream");
			exchange.sendResponseHeaders(200, body.length);
			exchange.getResponseBody().write(body);
			exchange.close();
		});
		mockNotifServer.start();

		registry.add("DOCUMENT_SERVICE_URL", () -> "http://127.0.0.1:" + mockDocServer.getAddress().getPort());
		registry.add("NOTIFICATION_SERVICE_URL", () -> "http://127.0.0.1:" + mockNotifServer.getAddress().getPort());
	}

	@AfterAll
	static void stopServers() {
		if (mockDocServer != null) mockDocServer.stop(0);
		if (mockNotifServer != null) mockNotifServer.stop(0);
	}

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private JwtDecoder jwtDecoder;

	@Test
	void routesDocumentsAndNotificationSseWithBufferingDisabledAndReturns503WhenDownstreamDown() throws Exception {
		mvc.perform(get("/api/documents/doc-1/download").param("expires", "9999999999").param("sig", "abc"))
				.andExpect(status().isOk());

		mvc.perform(get("/api/notifications/stream").param("ticket", "t1"))
				.andExpect(status().isOk())
				.andExpect(header().string("X-Accel-Buffering", "no"));

		when(jwtDecoder.decode("buyer-token")).thenReturn(Jwt.withTokenValue("buyer-token")
				.header("alg", "RS256").subject("1").claim("role", "BUYER")
				.issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300)).build());

		mvc.perform(get("/api/workflows").header("Authorization", "Bearer buyer-token"))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.code").value("SERVICE_UNAVAILABLE"));
	}

	@Test
	void aggregatedHealthReportsAllDownstreamServices() throws Exception {
		mvc.perform(get("/actuator/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.components.downstreamServices.details.rest-service").exists())
				.andExpect(jsonPath("$.components.downstreamServices.details.orchestrator-service").exists());
	}
}
