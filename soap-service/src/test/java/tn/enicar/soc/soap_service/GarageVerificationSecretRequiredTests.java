package tn.enicar.soc.soap_service;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "soap.internal-secret=",
        "spring.datasource.url=jdbc:h2:mem:soapNoSecret;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
class GarageVerificationSecretRequiredTests {
    private final HttpClient client = HttpClient.newHttpClient();

    @Value("${local.server.port}")
    private int port;

    @Test
    void deniesMutationWhenSharedSecretIsNotConfigured() throws Exception {
        String body = """
                <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/"
                               xmlns:gv="http://enicar.tn/soc/garage-verification">
                  <soap:Header><gv:ApiKey>any-supplied-key</gv:ApiKey></soap:Header>
                  <soap:Body>
                    <gv:registerGarageVerificationRequest>
                      <gv:garageId>g-201</gv:garageId><gv:name>Garage</gv:name>
                      <gv:address>1 Main St</gv:address><gv:status>APPROVED</gv:status>
                    </gv:registerGarageVerificationRequest>
                  </soap:Body>
                </soap:Envelope>
                """;
        HttpResponse<String> response = client.send(HttpRequest.newBuilder(
                        URI.create("http://localhost:" + port + "/ws"))
                        .header("Content-Type", "text/xml; charset=utf-8")
                        .POST(HttpRequest.BodyPublishers.ofString(body)).build(),
                HttpResponse.BodyHandlers.ofString());
        assertTrue(response.statusCode() >= 400);
    }

    @Test
    void deniesVerificationHistoryReadsWhenSharedSecretIsNotConfigured() throws Exception {
        String body = """
                <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/"
                               xmlns:gv="http://enicar.tn/soc/garage-verification">
                  <soap:Header><gv:ApiKey>any-supplied-key</gv:ApiKey></soap:Header>
                  <soap:Body><gv:getGarageVerificationRequest>
                    <gv:garageId>g-201</gv:garageId>
                  </gv:getGarageVerificationRequest></soap:Body>
                </soap:Envelope>
                """;
        HttpResponse<String> response = client.send(HttpRequest.newBuilder(
                        URI.create("http://localhost:" + port + "/ws"))
                        .header("Content-Type", "text/xml; charset=utf-8")
                        .POST(HttpRequest.BodyPublishers.ofString(body)).build(),
                HttpResponse.BodyHandlers.ofString());
        assertTrue(response.statusCode() >= 400);
    }
}
