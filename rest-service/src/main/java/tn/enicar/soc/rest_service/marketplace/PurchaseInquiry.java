package tn.enicar.soc.rest_service.marketplace;

import java.time.OffsetDateTime;

import tn.enicar.soc.rest_service.user.UserAccount;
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
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "purchase_inquiries", uniqueConstraints = @UniqueConstraint(columnNames = {"buyer_id", "listing_id"}))
public class PurchaseInquiry {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "buyer_id", nullable = false)
	private UserAccount buyer;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "listing_id", nullable = false)
	private CarListing listing;

	@Column(nullable = false, length = 1000)
	private String message;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private InquiryStatus status = InquiryStatus.NEW;

	@Column(nullable = false, updatable = false)
	private OffsetDateTime createdAt = OffsetDateTime.now();

	protected PurchaseInquiry() {
	}

	public PurchaseInquiry(UserAccount buyer, CarListing listing, String message) {
		this.buyer = buyer;
		this.listing = listing;
		this.message = message;
	}

	public void setStatus(InquiryStatus status) {
		this.status = status;
	}

	public Long getId() { return id; }
	public UserAccount getBuyer() { return buyer; }
	public CarListing getListing() { return listing; }
	public String getMessage() { return message; }
	public InquiryStatus getStatus() { return status; }
	public OffsetDateTime getCreatedAt() { return createdAt; }
}
