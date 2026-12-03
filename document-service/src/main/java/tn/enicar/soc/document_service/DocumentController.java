package tn.enicar.soc.document_service;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

	private final DocumentStorageService storage;
	private final DocumentRepository repository;

	public DocumentController(DocumentStorageService storage, DocumentRepository repository) {
		this.storage = storage;
		this.repository = repository;
	}

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	public DocumentDto upload(@AuthenticationPrincipal Jwt jwt,
			@RequestParam("file") MultipartFile file,
			@RequestParam(value = "category", defaultValue = "GENERAL") String category) {
		Long userId = Long.parseLong(jwt.getSubject());
		return DocumentDto.from(storage.store(userId, file, category));
	}

	@GetMapping
	public List<DocumentDto> mine(@AuthenticationPrincipal Jwt jwt) {
		Long userId = Long.parseLong(jwt.getSubject());
		return repository.findAllByOwnerIdOrderByCreatedAtDesc(userId).stream()
				.map(DocumentDto::from)
				.toList();
	}

	@GetMapping("/{id}")
	public DocumentDto metadata(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
		Long userId = Long.parseLong(jwt.getSubject());
		String role = jwt.getClaimAsString("role");
		return DocumentDto.from(storage.requireAuthorized(id, userId, role));
	}

	@PostMapping("/{id}/signed-url")
	public DocumentStorageService.SignedUrlResponse signedUrl(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
		Long userId = Long.parseLong(jwt.getSubject());
		String role = jwt.getClaimAsString("role");
		return storage.createSignedUrl(id, userId, role);
	}

	@GetMapping("/{id}/download")
	public ResponseEntity<byte[]> downloadSigned(@PathVariable String id,
			@RequestParam long expires, @RequestParam String sig) {
		var content = storage.readWithSignature(id, expires, sig);
		return fileResponse(content);
	}

	@GetMapping("/{id}/content")
	public ResponseEntity<byte[]> downloadAuthorized(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
		Long userId = Long.parseLong(jwt.getSubject());
		String role = jwt.getClaimAsString("role");
		return fileResponse(storage.readAuthorized(id, userId, role));
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
		Long userId = Long.parseLong(jwt.getSubject());
		String role = jwt.getClaimAsString("role");
		storage.delete(id, userId, role);
	}

	private static ResponseEntity<byte[]> fileResponse(DocumentStorageService.DocumentContent content) {
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.parseMediaType(content.metadata().getMimeType()));
		headers.setContentDisposition(ContentDisposition.inline()
				.filename(content.metadata().getOriginalFilename())
				.build());
		return ResponseEntity.ok().headers(headers).body(content.bytes());
	}

	public record DocumentDto(String id, Long ownerId, String originalFilename, String mimeType,
			long sizeBytes, String sha256, String category, OffsetDateTime createdAt) {
		static DocumentDto from(DocumentMetadata m) {
			return new DocumentDto(m.getId(), m.getOwnerId(), m.getOriginalFilename(),
					m.getMimeType(), m.getSizeBytes(), m.getSha256(), m.getCategory(), m.getCreatedAt());
		}
	}
}

