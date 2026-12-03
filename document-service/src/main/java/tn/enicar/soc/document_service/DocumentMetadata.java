package tn.enicar.soc.document_service;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "documents")
public class DocumentMetadata {

	@Id
	@Column(length = 64)
	private String id;

	@Column(nullable = false)
	private Long ownerId;

	@Column(nullable = false, length = 255)
	private String originalFilename;

	@Column(nullable = false, length = 100)
	private String mimeType;

	@Column(nullable = false)
	private long sizeBytes;

	@Column(nullable = false, length = 64)
	private String sha256;

	@Column(nullable = false, length = 40)
	private String category;

	@Column(nullable = false, updatable = false)
	private OffsetDateTime createdAt = OffsetDateTime.now();

	protected DocumentMetadata() {
	}

	public DocumentMetadata(String id, Long ownerId, String originalFilename, String mimeType,
			long sizeBytes, String sha256, String category) {
		this.id = id;
		this.ownerId = ownerId;
		this.originalFilename = originalFilename;
		this.mimeType = mimeType;
		this.sizeBytes = sizeBytes;
		this.sha256 = sha256;
		this.category = category;
		this.createdAt = OffsetDateTime.now();
	}

	public String getId() { return id; }
	public Long getOwnerId() { return ownerId; }
	public String getOriginalFilename() { return originalFilename; }
	public String getMimeType() { return mimeType; }
	public long getSizeBytes() { return sizeBytes; }
	public String getSha256() { return sha256; }
	public String getCategory() { return category; }
	public OffsetDateTime getCreatedAt() { return createdAt; }
}

