package tn.enicar.soc.rest_service.review;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import tn.enicar.soc.rest_service.booking.InspectionTicket;
import tn.enicar.soc.rest_service.garage.Garage;
import tn.enicar.soc.rest_service.user.UserAccount;

@Entity
@Table(name = "reviews")
public class Review {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "ticket_id", nullable = false, unique = true)
	private InspectionTicket ticket;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "buyer_id", nullable = false)
	private UserAccount buyer;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "garage_id", nullable = false)
	private Garage garage;

	@Column(nullable = false)
	private int rating;

	@Column(length = 1000)
	private String comment;

	@Column(nullable = false, updatable = false)
	private OffsetDateTime createdAt = OffsetDateTime.now();

	protected Review() {
	}

	public Review(InspectionTicket ticket, UserAccount buyer, Garage garage, int rating, String comment) {
		this.ticket = ticket;
		this.buyer = buyer;
		this.garage = garage;
		this.rating = rating;
		this.comment = comment;
		this.createdAt = OffsetDateTime.now();
	}

	public Long getId() { return id; }
	public InspectionTicket getTicket() { return ticket; }
	public UserAccount getBuyer() { return buyer; }
	public Garage getGarage() { return garage; }
	public int getRating() { return rating; }
	public String getComment() { return comment; }
	public OffsetDateTime getCreatedAt() { return createdAt; }
}

