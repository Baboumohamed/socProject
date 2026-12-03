package tn.enicar.soc.rest_service.booking;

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
import tn.enicar.soc.rest_service.garage.Garage;

@Entity
@Table(name = "ticket_assignments")
public class TicketAssignment {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "ticket_id", nullable = false)
	private InspectionTicket ticket;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "garage_id", nullable = false)
	private Garage garage;

	@Column(length = 120)
	private String mechanicName;

	@Column(nullable = false, length = 30)
	private String status;

	@Column(nullable = false)
	private boolean active = true;

	@Column(name = "active_ticket_id", unique = true)
	private Long activeTicketId;

	@Column(length = 500)
	private String notes;

	@Column(nullable = false, updatable = false)
	private OffsetDateTime assignedAt = OffsetDateTime.now();

	private OffsetDateTime respondedAt;

	protected TicketAssignment() {
	}

	public TicketAssignment(InspectionTicket ticket, Garage garage, String mechanicName, String notes) {
		this.ticket = ticket;
		this.garage = garage;
		this.mechanicName = mechanicName;
		this.notes = notes;
		this.status = "ASSIGNED";
		this.active = true;
		this.activeTicketId = ticket.getId();
		this.assignedAt = OffsetDateTime.now();
	}

	public void markResponded(String newStatus, String notes, boolean remainActive) {
		this.status = newStatus;
		if (notes != null) {
			this.notes = notes;
		}
		this.respondedAt = OffsetDateTime.now();
		this.active = remainActive;
		this.activeTicketId = remainActive ? ticket.getId() : null;
	}

	public Long getId() { return id; }
	public InspectionTicket getTicket() { return ticket; }
	public Garage getGarage() { return garage; }
	public String getMechanicName() { return mechanicName; }
	public String getStatus() { return status; }
	public boolean isActive() { return active; }
	public Long getActiveTicketId() { return activeTicketId; }
	public String getNotes() { return notes; }
	public OffsetDateTime getAssignedAt() { return assignedAt; }
	public OffsetDateTime getRespondedAt() { return respondedAt; }
}

