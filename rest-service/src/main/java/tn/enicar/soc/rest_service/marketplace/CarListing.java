package tn.enicar.soc.rest_service.marketplace;

import java.math.BigDecimal;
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
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import tn.enicar.soc.rest_service.user.UserAccount;
import tn.enicar.soc.rest_service.vehicle.Vehicle;

@Entity
@Table(name = "car_listings")
public class CarListing {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "vehicle_id", nullable = false, unique = true)
	private Vehicle vehicle;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal askingPrice;

	@Column(nullable = false, length = 3)
	private String currency;

	@Column(nullable = false, length = 2000)
	private String description;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ListingStatus status;

	@Column(nullable = false, updatable = false)
	private OffsetDateTime createdAt;

	@Column(nullable = false)
	private OffsetDateTime updatedAt = OffsetDateTime.now();

	protected CarListing() {
	}

	public CarListing(Vehicle vehicle, BigDecimal askingPrice, String currency, String description) {
		this.vehicle = vehicle;
		this.askingPrice = askingPrice;
		this.currency = currency;
		this.description = description;
		this.status = ListingStatus.AVAILABLE;
		OffsetDateTime now = OffsetDateTime.now();
		this.createdAt = now;
		this.updatedAt = now;
	}

	public void updateDetails(BigDecimal askingPrice, String currency, String description) {
		this.askingPrice = askingPrice;
		this.currency = currency;
		this.description = description;
		this.updatedAt = OffsetDateTime.now();
	}

	public void setStatus(ListingStatus status) {
		this.status = status;
		this.updatedAt = OffsetDateTime.now();
	}

	public Long getId() { return id; }
	public Vehicle getVehicle() { return vehicle; }
	public UserAccount getSeller() { return vehicle.getOwner(); }
	public BigDecimal getAskingPrice() { return askingPrice; }
	public String getCurrency() { return currency; }
	public String getDescription() { return description; }
	public ListingStatus getStatus() { return status; }
	public OffsetDateTime getCreatedAt() { return createdAt; }
	public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
