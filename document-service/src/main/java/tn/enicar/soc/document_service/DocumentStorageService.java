package tn.enicar.soc.document_service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DocumentStorageService {

	private final DocumentRepository repository;
	private final Path storageDir;
	private final byte[] hmacKey;
	private final long signedUrlTtlSeconds;
	private final RestClient restClient;
	private final String internalToken;

	public DocumentStorageService(DocumentRepository repository,
			RestClient.Builder restClientBuilder,
			@Value("${autoinspect.documents.storage-dir:/tmp/autoinspect-documents}") String storageDir,
			@Value("${autoinspect.documents.hmac-secret:dev-document-hmac-secret-2026}") String hmacSecret,
			@Value("${autoinspect.documents.signed-url-ttl-seconds:300}") long signedUrlTtlSeconds,
			@Value("${autoinspect.rest.url:http://localhost:8081}") String restUrl,
			@Value("${autoinspect.internal-token:dev-internal-token-2026}") String internalToken) throws IOException {
		this.repository = repository;
		this.storageDir = Path.of(storageDir).toAbsolutePath().normalize();
		Files.createDirectories(this.storageDir);
		this.hmacKey = hmacSecret.getBytes(StandardCharsets.UTF_8);
		this.signedUrlTtlSeconds = signedUrlTtlSeconds;
		this.restClient = restClientBuilder.baseUrl(restUrl).build();
		this.internalToken = internalToken;
	}

	@Transactional
	public DocumentMetadata store(Long ownerId, MultipartFile file, String category) {
		if (file == null || file.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Uploaded file is empty");
		}
		byte[] bytes;
		try {
			bytes = file.getBytes();
		} catch (IOException ex) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Failed to read uploaded file", ex);
		}
		String detectedMime = detectMimeFromMagicBytes(bytes);
		if (detectedMime == null) {
			throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
					"Unsupported file signature; allowed: JPEG, PNG, WEBP, PDF");
		}
		String sha256 = sha256Hex(bytes);
		String id = UUID.randomUUID().toString();
		Path target = storageDir.resolve(id).normalize();
		if (!target.startsWith(storageDir)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid storage path");
		}
		try {
			Files.write(target, bytes);
		} catch (IOException ex) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store document", ex);
		}
		String safeName = sanitizeFilename(file.getOriginalFilename());
		String safeCat = (category == null || category.isBlank()) ? "GENERAL" : category.trim().toUpperCase();
		return repository.save(new DocumentMetadata(id, ownerId, safeName, detectedMime, bytes.length, sha256, safeCat));
	}

	@Transactional(readOnly = true)
	public DocumentMetadata requireAuthorized(String id, Long userId, String role) {
		DocumentMetadata doc = repository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found"));
		if ("ADMIN".equalsIgnoreCase(role) || doc.getOwnerId().equals(userId)) {
			return doc;
		}
		if (!checkInternalAccess(id, userId, role)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied to this document");
		}
		return doc;
	}

	@Transactional(readOnly = true)
	public SignedUrlResponse createSignedUrl(String id, Long userId, String role) {
		requireAuthorized(id, userId, role);
		long expires = Instant.now().getEpochSecond() + signedUrlTtlSeconds;
		String sig = sign(id, expires);
		return new SignedUrlResponse("/api/documents/" + id + "/download?expires=" + expires + "&sig=" + sig,
				Instant.ofEpochSecond(expires).toString());
	}

	@Transactional(readOnly = true)
	public DocumentContent readWithSignature(String id, long expires, String sig) {
		if (Instant.now().getEpochSecond() > expires) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Signed download URL has expired");
		}
		String expected = sign(id, expires);
		if (sig == null || !MessageDigest.isEqual(
				expected.getBytes(StandardCharsets.UTF_8), sig.getBytes(StandardCharsets.UTF_8))) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Invalid signed download signature");
		}
		DocumentMetadata doc = repository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found"));
		return loadBytes(doc);
	}

	@Transactional(readOnly = true)
	public DocumentContent readAuthorized(String id, Long userId, String role) {
		return loadBytes(requireAuthorized(id, userId, role));
	}

	@Transactional
	public void delete(String id, Long userId, String role) {
		DocumentMetadata doc = repository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found"));
		if (!"ADMIN".equalsIgnoreCase(role) && !doc.getOwnerId().equals(userId)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the document owner or admin can delete");
		}
		repository.delete(doc);
		try {
			Files.deleteIfExists(storageDir.resolve(id).normalize());
		} catch (IOException ignored) {
		}
	}

	private DocumentContent loadBytes(DocumentMetadata doc) {
		Path path = storageDir.resolve(doc.getId()).normalize();
		if (!path.startsWith(storageDir) || !Files.exists(path)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Document content missing");
		}
		try {
			return new DocumentContent(doc, Files.readAllBytes(path));
		} catch (IOException ex) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to read document", ex);
		}
	}

	private boolean checkInternalAccess(String docId, Long userId, String role) {
		try {
			AccessResponse resp = restClient.get()
					.uri("/api/internal/documents/{id}/access?userId={userId}&role={role}", docId, userId, role)
					.header("X-Internal-Token", internalToken)
					.retrieve()
					.body(AccessResponse.class);
			return resp != null && resp.allowed();
		} catch (RuntimeException ex) {
			return false;
		}
	}

	private String sign(String id, long expires) {
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(hmacKey, "HmacSHA256"));
			byte[] raw = mac.doFinal((id + ":" + expires).getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(raw);
		} catch (Exception ex) {
			throw new IllegalStateException("HMAC signing failed", ex);
		}
	}

	public static String detectMimeFromMagicBytes(byte[] bytes) {
		if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
			return "image/jpeg";
		}
		if (bytes.length >= 8 && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G'
				&& bytes[4] == 0x0D && bytes[5] == 0x0A && bytes[6] == 0x1A && bytes[7] == 0x0A) {
			return "image/png";
		}
		if (bytes.length >= 12 && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
				&& bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
			return "image/webp";
		}
		if (bytes.length >= 5 && bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D' && bytes[3] == 'F' && bytes[4] == '-') {
			return "application/pdf";
		}
		return null;
	}

	private static String sha256Hex(byte[] bytes) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
		} catch (Exception ex) {
			throw new IllegalStateException("SHA-256 failed", ex);
		}
	}

	private static String sanitizeFilename(String name) {
		if (name == null || name.isBlank()) return "upload";
		String base = Path.of(name).getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
		return base.length() > 200 ? base.substring(0, 200) : base;
	}

	public record AccessResponse(boolean allowed, String resourceType) {
	}

	public record SignedUrlResponse(String url, String expiresAt) {
	}

	public record DocumentContent(DocumentMetadata metadata, byte[] bytes) {
	}
}

