package tn.enicar.soc.rest_service.garage;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "garage_documents")
public class GarageDocument {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "garage_id", nullable = false)
	private Garage garage;

	@Column(nullable = false, length = 64)
	private String documentId;

	@Column(nullable = false, length = 60)
	private String docType;

	@Column(nullable = false, updatable = false)
	private OffsetDateTime createdAt = OffsetDateTime.now();

	protected GarageDocument() {
	}

	public GarageDocument(Garage garage, String documentId, String docType) {
		this.garage = garage;
		this.documentId = documentId;
		this.docType = docType;
		this.createdAt = OffsetDateTime.now();
	}

	public Long getId() { return id; }
	public Garage getGarage() { return garage; }
	public String getDocumentId() { return documentId; }
	public String getDocType() { return docType; }
	public OffsetDateTime getCreatedAt() { return createdAt; }
}

