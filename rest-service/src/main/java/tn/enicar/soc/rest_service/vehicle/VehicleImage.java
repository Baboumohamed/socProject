package tn.enicar.soc.rest_service.vehicle;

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
@Table(name = "vehicle_images")
public class VehicleImage {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "vehicle_id", nullable = false)
	private Vehicle vehicle;

	@Column(nullable = false, length = 64)
	private String documentId;

	@Column(nullable = false)
	private int displayOrder;

	@Column(nullable = false, updatable = false)
	private OffsetDateTime createdAt = OffsetDateTime.now();

	protected VehicleImage() {
	}

	public VehicleImage(Vehicle vehicle, String documentId, int displayOrder) {
		this.vehicle = vehicle;
		this.documentId = documentId;
		this.displayOrder = displayOrder;
		this.createdAt = OffsetDateTime.now();
	}

	public Long getId() { return id; }
	public Vehicle getVehicle() { return vehicle; }
	public String getDocumentId() { return documentId; }
	public int getDisplayOrder() { return displayOrder; }
	public OffsetDateTime getCreatedAt() { return createdAt; }
}

