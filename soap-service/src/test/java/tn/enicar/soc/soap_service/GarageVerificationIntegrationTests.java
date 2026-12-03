package tn.enicar.soc.soap_service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "soap.internal-secret=test-api-key",
        "spring.datasource.url=jdbc:h2:mem:soapIntegration;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
class GarageVerificationIntegrationTests {
    private static final String NS = "http://enicar.tn/soc/garage-verification";
    private final HttpClient client = HttpClient.newHttpClient();

    @Value("${local.server.port}")
    private int port;

    @Test
    void publishesWsdlAndSupportsRegisterUpdateAndRetrieve() throws Exception {
        HttpResponse<String> wsdl = get("/ws/garageVerification.wsdl");
        assertEquals(200, wsdl.statusCode());
        assertTrue(wsdl.body().contains("GarageVerificationPort"));
        assertTrue(wsdl.body().contains("registerGarageVerificationRequest"));
        assertTrue(wsdl.body().contains("updateGarageVerificationRequest"));
        assertTrue(wsdl.body().contains("getGarageVerificationRequest"));
        assertTrue(wsdl.body().contains("ApiKey"));

        assertEquals(200, soap("registerGarageVerificationRequest",
                "<gv:garageId>g-101</gv:garageId><gv:name>Central Garage</gv:name>" +
                        "<gv:address>1 Main St</gv:address><gv:status>PENDING</gv:status>" +
                        "<gv:auditNotes>Initial inspection</gv:auditNotes>", true).statusCode());
        HttpResponse<String> update = soap("updateGarageVerificationRequest",
                "<gv:garageId>g-101</gv:garageId><gv:status>APPROVED</gv:status>" +
                        "<gv:auditNotes>Documents verified</gv:auditNotes>", true);
        assertEquals(200, update.statusCode());
        assertTrue(update.body().contains("APPROVED"));

        HttpResponse<String> retrieved = soap("getGarageVerificationRequest",
                "<gv:garageId>g-101</gv:garageId>", true);
        assertEquals(200, retrieved.statusCode());
        assertTrue(retrieved.body().contains("Central Garage"));
        assertTrue(retrieved.body().contains("Initial inspection"));
        assertTrue(retrieved.body().contains("Documents verified"));
    }

    @Test
    void rejectsInvalidStatus() throws Exception {
        HttpResponse<String> response = soap("registerGarageVerificationRequest",
                "<gv:garageId>g-102</gv:garageId><gv:name>Garage</gv:name>" +
                        "<gv:address>1 Main St</gv:address><gv:status>UNKNOWN</gv:status>", true);
        assertTrue(response.statusCode() >= 400);
        assertTrue(response.body().contains("INVALID_STATUS"));
    }

    @Test
    void verifiesCredentialsHistoryAndCertifiedInspections() throws Exception {
        assertEquals(200, soap("registerGarageVerificationRequest",
                "<gv:garageId>g-301</gv:garageId><gv:name>Certified Garage</gv:name>" +
                        "<gv:address>20 Lac St</gv:address><gv:status>APPROVED</gv:status>" +
                        "<gv:licenseNumber>LIC-2026</gv:licenseNumber>", true).statusCode());

        HttpResponse<String> verify = soap("verifyGarageCredentialsRequest",
                "<gv:garageId>g-301</gv:garageId><gv:licenseNumber>LIC-2026</gv:licenseNumber>", true);
        assertEquals(200, verify.statusCode());
        assertTrue(verify.body().contains(">true<"));

        HttpResponse<String> history = soap("getVerificationHistoryRequest",
                "<gv:garageId>g-301</gv:garageId>", true);
        assertEquals(200, history.statusCode());
        assertTrue(history.body().contains("APPROVED"));

        HttpResponse<String> cert = soap("recordCertifiedInspectionRequest",
                "<gv:recordId>cert-1</gv:recordId><gv:ticketId>t-100</gv:ticketId>" +
                        "<gv:garageId>g-301</gv:garageId><gv:vehicleVin>VIN123</gv:vehicleVin>" +
                        "<gv:overallVerdict>PASS</gv:overallVerdict><gv:inspectorName>Ali</gv:inspectorName>", true);
        assertEquals(200, cert.statusCode());
        assertTrue(cert.body().contains("cert-1"));

        HttpResponse<String> getCert = soap("getCertifiedInspectionRequest",
                "<gv:ticketId>t-100</gv:ticketId>", true);
        assertEquals(200, getCert.statusCode());
        assertTrue(getCert.body().contains("PASS"));
    }

    private HttpResponse<String> get(String path) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(url(path))).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> soap(String operation, String fields, boolean withKey) throws Exception {
        String header = withKey
                ? "<soap:Header><gv:ApiKey>test-api-key</gv:ApiKey></soap:Header>" : "";
        String body = """
                <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/"
                               xmlns:gv="%s">
                  %s
                  <soap:Body><gv:%s>%s</gv:%s></soap:Body>
                </soap:Envelope>
                """.formatted(NS, header, operation, fields, operation);
        return client.send(HttpRequest.newBuilder(URI.create(url("/ws")))
                        .header("Content-Type", "text/xml; charset=utf-8")
                        .POST(HttpRequest.BodyPublishers.ofString(body)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }
}
