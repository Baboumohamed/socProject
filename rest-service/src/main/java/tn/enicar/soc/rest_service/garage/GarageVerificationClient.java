package tn.enicar.soc.rest_service.garage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@Component
public class GarageVerificationClient {

	private static final String NAMESPACE = "http://enicar.tn/soc/garage-verification";
	private final RestClient client;
	private final String apiKey;
	private final String url;

	public GarageVerificationClient(RestClient.Builder builder,
			@Value("${autoinspect.soap.url:http://localhost:8082/ws}") String url,
			@Value("${autoinspect.soap.api-key:}") String apiKey) {
		this.client = builder.build();
		this.apiKey = apiKey;
		this.url = url;
	}

	public void register(Garage garage, GarageStatus status, String notes) {
		requireApiKey();
		String payload = "<gv:registerGarageVerificationRequest>"
				+ element("garageId", garage.getId().toString())
				+ element("name", garage.getName())
				+ element("address", garage.getAddress())
				+ element("status", status.name())
				+ element("auditNotes", notes)
				+ "</gv:registerGarageVerificationRequest>";
		post(payload);
	}

	public void update(Garage garage, GarageStatus status, String notes) {
		requireApiKey();
		String payload = "<gv:updateGarageVerificationRequest>"
				+ element("garageId", garage.getId().toString())
				+ element("status", status.name())
				+ element("auditNotes", notes)
				+ "</gv:updateGarageVerificationRequest>";
		post(payload);
	}

	private void post(String operation) {
		String envelope = """
				<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/"
				               xmlns:gv="%s">
				  <soap:Header><gv:ApiKey>%s</gv:ApiKey></soap:Header>
				  <soap:Body>%s</soap:Body>
				</soap:Envelope>
				""".formatted(NAMESPACE, escape(apiKey), operation);
		try {
			client.post().uri(url).header("Content-Type", "text/xml; charset=utf-8")
					.body(envelope).retrieve().toBodilessEntity();
		} catch (RuntimeException exception) {
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"Garage verification service rejected or could not process the request", exception);
		}
	}

	private void requireApiKey() {
		if (apiKey.isBlank()) {
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"Garage verification service is not configured");
		}
	}

	private static String element(String name, String value) {
		return "<gv:" + name + ">" + escape(value) + "</gv:" + name + ">";
	}

	private static String escape(String value) {
		return value.replace("&", "&amp;").replace("<", "&lt;")
				.replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;");
	}
}
