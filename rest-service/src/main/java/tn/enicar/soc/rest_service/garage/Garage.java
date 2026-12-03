package tn.enicar.soc.rest_service.garage;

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
import jakarta.persistence.Version;
import tn.enicar.soc.rest_service.user.UserAccount;

@Entity
@Table(name = "garages")
public class Garage {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Version
	private Long version = 0L;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "account_id", nullable = false, unique = true)
	private UserAccount account;

	@Column(nullable = false, length = 120)
	private String name;

	@Column(nullable = false, length = 300)
	private String address;

	@Column(nullable = false, length = 30)
	private String phone;

	@Column(nullable = false)
	private double latitude;

	@Column(nullable = false)
	private double longitude;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private GarageStatus status;

	@Column(length = 80)
	private String businessRegNumber;

	@Column(length = 500)
	private String servicesOffered;

	@Column(length = 500)
	private String equipmentInfo;

	@Column(length = 300)
	private String workingHours;

	@Column(length = 1000)
	private String reviewNotes;

	@Column(nullable = false, updatable = false)
	private OffsetDateTime createdAt = OffsetDateTime.now();

	@Column(nullable = false)
	private OffsetDateTime updatedAt = OffsetDateTime.now();

	protected Garage() {
	}

	public Garage(UserAccount account, String name, String address, String phone, double latitude, double longitude) {
		this(account, name, address, phone, latitude, longitude, null, null, null, null);
	}

	public Garage(UserAccount account, String name, String address, String phone, double latitude, double longitude,
			String businessRegNumber, String servicesOffered, String equipmentInfo, String workingHours) {
		this.account = account;
		this.name = name;
		this.address = address;
		this.phone = phone;
		this.latitude = latitude;
		this.longitude = longitude;
		this.businessRegNumber = businessRegNumber;
		this.servicesOffered = servicesOffered;
		this.equipmentInfo = equipmentInfo;
		this.workingHours = workingHours;
		this.status = GarageStatus.PENDING;
		OffsetDateTime now = OffsetDateTime.now();
		this.createdAt = now;
		this.updatedAt = now;
	}

	public void updateProfile(String name, String address, String phone, double latitude, double longitude,
			String businessRegNumber, String servicesOffered, String equipmentInfo, String workingHours) {
		this.name = name;
		this.address = address;
		this.phone = phone;
		this.latitude = latitude;
		this.longitude = longitude;
		this.businessRegNumber = businessRegNumber;
		this.servicesOffered = servicesOffered;
		this.equipmentInfo = equipmentInfo;
		this.workingHours = workingHours;
		this.updatedAt = OffsetDateTime.now();
	}

	public void setStatus(GarageStatus status) {
		setStatus(status, this.reviewNotes);
	}

	public void setStatus(GarageStatus status, String reviewNotes) {
		this.status = status;
		if (reviewNotes != null) {
			this.reviewNotes = reviewNotes;
		}
		this.updatedAt = OffsetDateTime.now();
	}

	public Long getId() { return id; }
	public Long getVersion() { return version; }
	public UserAccount getAccount() { return account; }
	public String getName() { return name; }
	public String getAddress() { return address; }
	public String getPhone() { return phone; }
	public double getLatitude() { return latitude; }
	public double getLongitude() { return longitude; }
	public GarageStatus getStatus() { return status; }
	public String getBusinessRegNumber() { return businessRegNumber; }
	public String getServicesOffered() { return servicesOffered; }
	public String getEquipmentInfo() { return equipmentInfo; }
	public String getWorkingHours() { return workingHours; }
	public String getReviewNotes() { return reviewNotes; }
	public OffsetDateTime getCreatedAt() { return createdAt; }
	public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
