package tn.enicar.soc.document_service;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import tools.jackson.databind.ObjectMapper;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:doc-test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=validate",
		"autoinspect.documents.storage-dir=${java.io.tmpdir}/autoinspect-doc-test"
})
@AutoConfigureMockMvc
class DocumentServiceTests {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private ObjectMapper objectMapper;

	@MockitoBean
	private JwtDecoder jwtDecoder;

	@Test
	void rejectsInvalidMagicBytesAndSupportsUploadPlusSignedDownload() throws Exception {
		MockMultipartFile fakeExe = new MockMultipartFile(
				"file", "bad.png", "image/png", "NOT_A_PNG_FILE".getBytes(StandardCharsets.UTF_8));
		mvc.perform(multipart("/api/documents")
						.file(fakeExe)
						.with(jwt().jwt(j -> j.subject("10").claim("role", "BUYER"))))
				.andExpect(status().isUnsupportedMediaType());

		byte[] pngBytes = new byte[] { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3, 4 };
		MockMultipartFile validPng = new MockMultipartFile("file", "car.png", "image/png", pngBytes);

		MvcResult upload = mvc.perform(multipart("/api/documents")
						.file(validPng)
						.param("category", "VEHICLE_PHOTO")
						.with(jwt().jwt(j -> j.subject("10").claim("role", "BUYER"))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.mimeType").value("image/png"))
				.andExpect(jsonPath("$.sha256").isNotEmpty())
				.andReturn();
		String docId = objectMapper.readTree(upload.getResponse().getContentAsString()).get("id").asText();

		// Another non-admin user without internal link gets 403
		mvc.perform(get("/api/documents/{id}", docId)
						.with(jwt().jwt(j -> j.subject("99").claim("role", "BUYER"))))
				.andExpect(status().isForbidden());

		MvcResult signedRes = mvc.perform(post("/api/documents/{id}/signed-url", docId)
						.with(jwt().jwt(j -> j.subject("10").claim("role", "BUYER"))))
				.andExpect(status().isOk())
				.andReturn();
		String signedUrl = objectMapper.readTree(signedRes.getResponse().getContentAsString()).get("url").asText();

		mvc.perform(get(signedUrl))
				.andExpect(status().isOk())
				.andExpect(content().bytes(pngBytes));

		mvc.perform(get(signedUrl + "tampered"))
				.andExpect(status().isForbidden());
	}
}

