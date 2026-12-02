package tn.enicar.soc.rest_service.vehicle;

import tn.enicar.soc.rest_service.user.UserAccount;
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

	protected Vehicle() {
	}

	public Vehicle(UserAccount owner, String make, String model, int manufacturingYear,
			String registrationNumber, String vin, int mileage, String fuelType,
			String transmission, String location, Double latitude, Double longitude) {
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
	}

	public Long getId() {
		return id;
	}

	public UserAccount getOwner() {
		return owner;
	}

	public String getMake() {
		return make;
	}

	public String getModel() {
		return model;
	}

	public int getManufacturingYear() {
		return manufacturingYear;
	}

	public String getRegistrationNumber() {
		return registrationNumber;
	}

	public String getVin() {
		return vin;
	}

	public int getMileage() {
		return mileage;
	}

	public String getFuelType() {
		return fuelType;
	}

	public String getTransmission() {
		return transmission;
	}

	public String getLocation() {
		return location;
	}

	public Double getLatitude() {
		return latitude;
	}

	public Double getLongitude() {
		return longitude;
	}
}
