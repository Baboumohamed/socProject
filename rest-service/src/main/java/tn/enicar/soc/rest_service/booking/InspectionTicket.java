package tn.enicar.soc.rest_service.booking;

import java.time.OffsetDateTime;

import tn.enicar.soc.rest_service.catalog.InspectionPackage;
import tn.enicar.soc.rest_service.garage.Garage;
import tn.enicar.soc.rest_service.marketplace.CarListing;
import tn.enicar.soc.rest_service.user.UserAccount;
import tn.enicar.soc.rest_service.vehicle.Vehicle;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "inspection_tickets")
public class InspectionTicket {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "buyer_id", nullable = false)
	private UserAccount buyer;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "vehicle_id")
	private Vehicle vehicle;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "listing_id")
	private CarListing listing;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "garage_id", nullable = false)
	private Garage garage;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "package_id", nullable = false)
	private InspectionPackage inspectionPackage;

	@Column(nullable = false)
	private OffsetDateTime preferredAt;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 40)
	private TicketStatus status;

	@Column(nullable = false, updatable = false)
	private OffsetDateTime createdAt;

	protected InspectionTicket() {
	}

	public InspectionTicket(UserAccount buyer, Vehicle vehicle, CarListing listing, Garage garage,
			InspectionPackage inspectionPackage, OffsetDateTime preferredAt, OffsetDateTime createdAt) {
		if ((vehicle == null) == (listing == null)) {
			throw new IllegalArgumentException("A booking must refer to exactly one vehicle or marketplace listing");
		}
		this.buyer = buyer;
		this.vehicle = vehicle;
		this.listing = listing;
		this.garage = garage;
		this.inspectionPackage = inspectionPackage;
		this.preferredAt = preferredAt;
		this.createdAt = createdAt;
		this.status = TicketStatus.PENDING_ASSIGNMENT;
	}

	public void cancel() {
		if (status != TicketStatus.CREATED
				&& status != TicketStatus.PENDING_SELLER_CONFIRMATION
				&& status != TicketStatus.PENDING_ASSIGNMENT) {
			throw new IllegalStateException("Ticket can no longer be cancelled by the buyer");
		}
		status = TicketStatus.CANCELLED;
	}

	public void schedule() {
		if (status != TicketStatus.PENDING_ASSIGNMENT) {
			throw new IllegalStateException("Only pending inspection requests can be scheduled");
		}
		status = TicketStatus.SCHEDULED;
	}

	public void reject() {
		if (status != TicketStatus.PENDING_ASSIGNMENT) {
			throw new IllegalStateException("Only pending inspection requests can be rejected");
		}
		status = TicketStatus.REJECTED;
	}

	public Long getId() {
		return id;
	}

	public UserAccount getBuyer() {
		return buyer;
	}

	public Vehicle getVehicle() {
		return vehicle;
	}

	public CarListing getListing() {
		return listing;
	}

	public Garage getGarage() {
		return garage;
	}

	public InspectionPackage getInspectionPackage() {
		return inspectionPackage;
	}

	public OffsetDateTime getPreferredAt() {
		return preferredAt;
	}

	public TicketStatus getStatus() {
		return status;
	}

	public OffsetDateTime getCreatedAt() {
		return createdAt;
	}
}
