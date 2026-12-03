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
import tn.enicar.soc.rest_service.user.UserAccount;

@Entity
@Table(name = "vehicles")
public class Vehicle {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "owner_id", nullable = false)
	private UserAccount owner;

	@Column(nullable = false, length = 80)
	private String make;

	@Column(nullable = false, length = 80)
	private String model;

	@Column(nullable = false)
	private int manufacturingYear;

	@Column(unique = true, length = 20)
	private String registrationNumber;

	@Column(length = 17)
	private String vin;

	@Column(nullable = false)
	private int mileage;

	@Column(nullable = false, length = 30)
	private String fuelType;

	@Column(nullable = false, length = 30)
	private String transmission;

	@Column(nullable = false, length = 300)
	private String location;

	private Double latitude;

	private Double longitude;

	@Column(length = 1000)
	private String additionalInfo;

	@Column(length = 40)
	private String color;

	@Column(nullable = false)
	private int ownersCount = 1;

	@Column(nullable = false)
	private boolean accidentFree = true;

	@Column(length = 1000)
	private String accidentDescription;

	@Column(length = 1000)
	private String conditionNotes;

	@Column(nullable = false, updatable = false)
	private OffsetDateTime createdAt = OffsetDateTime.now();

	@Column(nullable = false)
	private OffsetDateTime updatedAt = OffsetDateTime.now();

	protected Vehicle() {
	}

	public Vehicle(UserAccount owner, String make, String model, int manufacturingYear,
			String registrationNumber, String vin, int mileage, String fuelType,
			String transmission, String location, Double latitude, Double longitude) {
		this(owner, make, model, manufacturingYear, registrationNumber, vin, mileage, fuelType,
				transmission, location, latitude, longitude, null);
	}

	public Vehicle(UserAccount owner, String make, String model, int manufacturingYear,
			String registrationNumber, String vin, int mileage, String fuelType,
			String transmission, String location, Double latitude, Double longitude, String additionalInfo) {
		this(owner, make, model, manufacturingYear, registrationNumber, vin, mileage, fuelType,
				transmission, location, latitude, longitude, additionalInfo, null, 1, true, null, null);
	}

	public Vehicle(UserAccount owner, String make, String model, int manufacturingYear,
			String registrationNumber, String vin, int mileage, String fuelType,
			String transmission, String location, Double latitude, Double longitude, String additionalInfo,
			String color, int ownersCount, boolean accidentFree, String accidentDescription, String conditionNotes) {
		this.owner = owner;
		this.make = make;
		this.model = model;
		this.manufacturingYear = manufacturingYear;
		this.registrationNumber = registrationNumber;
		this.vin = vin;
		this.mileage = mileage;
		this.fuelType = fuelType;
		this.transmission = transmission;
		this.location = location;
		this.latitude = latitude;
		this.longitude = longitude;
		this.additionalInfo = additionalInfo;
		this.color = color;
		this.ownersCount = Math.max(1, ownersCount);
		this.accidentFree = accidentFree;
		this.accidentDescription = accidentDescription;
		this.conditionNotes = conditionNotes;
		OffsetDateTime now = OffsetDateTime.now();
		this.createdAt = now;
		this.updatedAt = now;
	}

	public void updateDetails(String make, String model, int manufacturingYear, String registrationNumber,
			String vin, int mileage, String fuelType, String transmission, String location,
			Double latitude, Double longitude, String additionalInfo) {
		updateDetails(make, model, manufacturingYear, registrationNumber, vin, mileage, fuelType,
				transmission, location, latitude, longitude, additionalInfo,
				this.color, this.ownersCount, this.accidentFree, this.accidentDescription, this.conditionNotes);
	}

	public void updateDetails(String make, String model, int manufacturingYear, String registrationNumber,
			String vin, int mileage, String fuelType, String transmission, String location,
			Double latitude, Double longitude, String additionalInfo,
			String color, int ownersCount, boolean accidentFree, String accidentDescription, String conditionNotes) {
		this.make = make;
		this.model = model;
		this.manufacturingYear = manufacturingYear;
		this.registrationNumber = registrationNumber;
		this.vin = vin;
		this.mileage = mileage;
		this.fuelType = fuelType;
		this.transmission = transmission;
		this.location = location;
		this.latitude = latitude;
		this.longitude = longitude;
		this.additionalInfo = additionalInfo;
		this.color = color;
		this.ownersCount = Math.max(1, ownersCount);
		this.accidentFree = accidentFree;
		this.accidentDescription = accidentDescription;
		this.conditionNotes = conditionNotes;
		this.updatedAt = OffsetDateTime.now();
	}

	public Long getId() { return id; }
	public UserAccount getOwner() { return owner; }
	public String getMake() { return make; }
	public String getModel() { return model; }
	public int getManufacturingYear() { return manufacturingYear; }
	public String getRegistrationNumber() { return registrationNumber; }
	public String getVin() { return vin; }
	public int getMileage() { return mileage; }
	public String getFuelType() { return fuelType; }
	public String getTransmission() { return transmission; }
	public String getLocation() { return location; }
	public Double getLatitude() { return latitude; }
	public Double getLongitude() { return longitude; }
	public String getAdditionalInfo() { return additionalInfo; }
	public String getColor() { return color; }
	public int getOwnersCount() { return ownersCount; }
	public boolean isAccidentFree() { return accidentFree; }
	public String getAccidentDescription() { return accidentDescription; }
	public String getConditionNotes() { return conditionNotes; }
	public OffsetDateTime getCreatedAt() { return createdAt; }
	public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
