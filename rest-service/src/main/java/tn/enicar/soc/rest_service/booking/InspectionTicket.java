package tn.enicar.soc.rest_service.booking;

import java.time.OffsetDateTime;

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
import jakarta.persistence.Version;
import tn.enicar.soc.rest_service.catalog.InspectionPackage;
import tn.enicar.soc.rest_service.garage.Garage;
import tn.enicar.soc.rest_service.marketplace.CarListing;
import tn.enicar.soc.rest_service.user.UserAccount;
import tn.enicar.soc.rest_service.vehicle.Vehicle;

@Entity
@Table(name = "inspection_tickets")
public class InspectionTicket {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Version
	private Long version = 0L;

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

	@Column(nullable = false)
	private boolean sellerConfirmed = false;

	private OffsetDateTime scheduledStart;
	private OffsetDateTime scheduledEnd;
	private OffsetDateTime startedAt;
	private OffsetDateTime completedAt;

	@Column(length = 500)
	private String cancellationReason;

	@Column(length = 500)
	private String rejectionReason;

	@Column(nullable = false, updatable = false)
	private OffsetDateTime createdAt;

	@Column(nullable = false)
	private OffsetDateTime updatedAt = OffsetDateTime.now();

	protected InspectionTicket() {
	}

	public InspectionTicket(UserAccount buyer, Vehicle vehicle, CarListing listing, Garage garage,
			InspectionPackage inspectionPackage, OffsetDateTime preferredAt, OffsetDateTime createdAt) {
		this(buyer, vehicle, listing, garage, inspectionPackage, preferredAt, createdAt, TicketStatus.PENDING_ASSIGNMENT);
	}

	public InspectionTicket(UserAccount buyer, Vehicle vehicle, CarListing listing, Garage garage,
			InspectionPackage inspectionPackage, OffsetDateTime preferredAt, OffsetDateTime createdAt,
			TicketStatus initialStatus) {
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
		this.updatedAt = createdAt;
		this.status = initialStatus;
		this.sellerConfirmed = initialStatus != TicketStatus.PENDING_SELLER_CONFIRMATION;
	}

	public void transitionTo(TicketStatus next) {
		TicketStateMachine.assertTransition(this.status, next);
		this.status = next;
		this.updatedAt = OffsetDateTime.now();
	}

	public void confirmBySeller() {
		transitionTo(TicketStatus.PENDING_ASSIGNMENT);
		this.sellerConfirmed = true;
	}

	public void rejectBySeller(String reason) {
		TicketStateMachine.assertTransition(this.status, TicketStatus.REJECTED);
		this.status = TicketStatus.REJECTED;
		this.rejectionReason = reason;
		this.updatedAt = OffsetDateTime.now();
	}

	public void assign() {
		transitionTo(TicketStatus.ASSIGNED);
	}

	public void acceptAssignment() {
		transitionTo(TicketStatus.ACCEPTED);
	}

	public void schedule() {
		if (status != TicketStatus.PENDING_ASSIGNMENT && status != TicketStatus.ASSIGNED && status != TicketStatus.ACCEPTED) {
			throw new IllegalStateException("Only pending or accepted inspection requests can be scheduled");
		}
		TicketStateMachine.assertTransition(this.status, TicketStatus.SCHEDULED);
		this.status = TicketStatus.SCHEDULED;
		this.scheduledStart = this.preferredAt;
		this.scheduledEnd = this.preferredAt.plusMinutes(this.inspectionPackage.getEstimatedMinutes());
		this.updatedAt = OffsetDateTime.now();
	}

	public void startInspection() {
		transitionTo(TicketStatus.IN_PROGRESS);
		this.startedAt = OffsetDateTime.now();
	}

	public void completeInspection() {
		transitionTo(TicketStatus.COMPLETED);
		this.completedAt = OffsetDateTime.now();
	}

	public void cancel() {
		cancel(null);
	}

	public void cancel(String reason) {
		if (!TicketStateMachine.isBuyerCancellable(this.status)) {
			throw new IllegalStateException("Ticket can no longer be cancelled by the buyer");
		}
		TicketStateMachine.assertTransition(this.status, TicketStatus.CANCELLED);
		this.status = TicketStatus.CANCELLED;
		this.cancellationReason = reason;
		this.updatedAt = OffsetDateTime.now();
	}

	public void reject() {
		reject(null);
	}

	public void reject(String reason) {
		if (status != TicketStatus.PENDING_ASSIGNMENT && status != TicketStatus.ASSIGNED) {
			throw new IllegalStateException("Only pending inspection requests can be rejected");
		}
		TicketStateMachine.assertTransition(this.status, TicketStatus.REJECTED);
		this.status = TicketStatus.REJECTED;
		this.rejectionReason = reason;
		this.updatedAt = OffsetDateTime.now();
	}

	public void reschedule(OffsetDateTime newPreferredAt) {
		if (status == TicketStatus.IN_PROGRESS || status == TicketStatus.COMPLETED
				|| status == TicketStatus.CANCELLED || status == TicketStatus.REJECTED) {
			throw new IllegalStateException("Ticket in status " + status + " cannot be rescheduled");
		}
		this.preferredAt = newPreferredAt;
		if (this.scheduledStart != null) {
			this.scheduledStart = newPreferredAt;
			this.scheduledEnd = newPreferredAt.plusMinutes(this.inspectionPackage.getEstimatedMinutes());
		}
		this.updatedAt = OffsetDateTime.now();
	}

	public Vehicle resolvedVehicle() {
		return listing != null ? listing.getVehicle() : vehicle;
	}

	public Long getId() { return id; }
	public Long getVersion() { return version; }
	public UserAccount getBuyer() { return buyer; }
	public Vehicle getVehicle() { return vehicle; }
	public CarListing getListing() { return listing; }
	public Garage getGarage() { return garage; }
	public InspectionPackage getInspectionPackage() { return inspectionPackage; }
	public OffsetDateTime getPreferredAt() { return preferredAt; }
	public TicketStatus getStatus() { return status; }
	public boolean isSellerConfirmed() { return sellerConfirmed; }
	public OffsetDateTime getScheduledStart() { return scheduledStart; }
	public OffsetDateTime getScheduledEnd() { return scheduledEnd; }
	public OffsetDateTime getStartedAt() { return startedAt; }
	public OffsetDateTime getCompletedAt() { return completedAt; }
	public String getCancellationReason() { return cancellationReason; }
	public String getRejectionReason() { return rejectionReason; }
	public OffsetDateTime getCreatedAt() { return createdAt; }
	public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
