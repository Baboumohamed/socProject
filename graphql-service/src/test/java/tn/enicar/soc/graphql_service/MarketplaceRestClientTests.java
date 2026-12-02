package tn.enicar.soc.graphql_service;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class MarketplaceRestClientTests {

	@Test
	void forwardsCredentialsAndMutationBodyToRest() {
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		MarketplaceRestClient client = new MarketplaceRestClient(builder, "http://localhost:8081");
		server.expect(requestTo("http://localhost:8081/api/listings/7/inquiries"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header("Authorization", "Basic dGVzdA=="))
				.andExpect(content().json("{\"message\":\"Interested\"}"))
				.andRespond(withSuccess("""
						{"id":9,"listingId":7,"make":"Volvo","model":"V60","message":"Interested",
						"status":"NEW","buyerEmail":null}
						""", MediaType.APPLICATION_JSON));

		var result = client.contactSeller("Basic dGVzdA==", 7L, "Interested");

		org.junit.jupiter.api.Assertions.assertEquals("NEW", result.status());
		server.verify();
	}
}
