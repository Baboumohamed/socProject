package tn.enicar.soc.api_gateway.web;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

@Component("downstreamServices")
public class DownstreamServicesHealthIndicator implements HealthIndicator {

	private final Map<String, String> serviceHealthUrls;
	private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();

	public DownstreamServicesHealthIndicator(
			@Value("${autoinspect.services.rest:http://localhost:8081}") String restUrl,
			@Value("${autoinspect.services.soap:http://localhost:8082}") String soapUrl,
			@Value("${autoinspect.services.graphql:http://localhost:8083}") String graphqlUrl,
			@Value("${autoinspect.services.notification:http://localhost:8084}") String notificationUrl,
			@Value("${autoinspect.services.document:http://localhost:8085}") String documentUrl,
			@Value("${autoinspect.services.orchestrator:http://localhost:8086}") String orchestratorUrl,
			@Value("${autoinspect.services.grpc-health:http://localhost:9091}") String grpcHealthUrl) {
		this.serviceHealthUrls = new LinkedHashMap<>();
		this.serviceHealthUrls.put("rest-service", restUrl + "/actuator/health");
		this.serviceHealthUrls.put("soap-service", soapUrl + "/actuator/health");
		this.serviceHealthUrls.put("graphql-service", graphqlUrl + "/actuator/health");
		this.serviceHealthUrls.put("notification-service", notificationUrl + "/actuator/health");
		this.serviceHealthUrls.put("document-service", documentUrl + "/actuator/health");
		this.serviceHealthUrls.put("orchestrator-service", orchestratorUrl + "/actuator/health");
		this.serviceHealthUrls.put("grpc-service", grpcHealthUrl + "/actuator/health");
	}

	@Override
	public Health health() {
		Map<String, String> details = new LinkedHashMap<>();
		for (var entry : serviceHealthUrls.entrySet()) {
			details.put(entry.getKey(), probe(entry.getValue()));
		}
		return Health.up().withDetails(details).build();
	}

	private String probe(String url) {
		try {
			HttpRequest req = HttpRequest.newBuilder(URI.create(url))
					.timeout(Duration.ofSeconds(2))
					.GET().build();
			HttpResponse<Void> resp = http.send(req, HttpResponse.BodyHandlers.discarding());
			return resp.statusCode() == 200 ? "UP" : "DOWN(" + resp.statusCode() + ")";
		} catch (Exception ex) {
			return "UNAVAILABLE";
		}
	}
}
