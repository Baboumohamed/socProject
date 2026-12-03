package tn.enicar.soc.rest_service.garage;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

class GarageVerificationClientTests {

	@Test
	void sendsAuthenticatedEscapedGarageRegistrationToSoap() {
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		GarageVerificationClient client = new GarageVerificationClient(builder, "http://soap.test/ws", "key&secret");
		Garage garage = mock(Garage.class);
		when(garage.getId()).thenReturn(7L);
		when(garage.getName()).thenReturn("Garage & Sons");
		when(garage.getAddress()).thenReturn("1 <Main> St");
		server.expect(requestTo("http://soap.test/ws"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(content().string(containsString("<gv:ApiKey>key&amp;secret</gv:ApiKey>")))
				.andExpect(content().string(containsString("<gv:name>Garage &amp; Sons</gv:name>")))
				.andExpect(content().string(containsString("<gv:address>1 &lt;Main&gt; St</gv:address>")))
				.andRespond(withSuccess("<soap:Envelope/>", MediaType.TEXT_XML));

		client.register(garage, GarageStatus.PENDING, "Application submitted");

		server.verify();
	}

	@Test
	void failsClosedWithoutConfiguredApiKey() {
		GarageVerificationClient client = new GarageVerificationClient(
				RestClient.builder(), "http://soap.test/ws", "");

		assertThrows(ResponseStatusException.class,
				() -> client.register(mock(Garage.class), GarageStatus.PENDING, "Application submitted"));
	}
}
