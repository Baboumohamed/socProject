package tn.enicar.soc.rest_service.garage;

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
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "garages")
public class Garage {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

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

	protected Garage() {
	}

	public Garage(UserAccount account, String name, String address, String phone, double latitude, double longitude) {
		this.account = account;
		this.name = name;
		this.address = address;
		this.phone = phone;
		this.latitude = latitude;
		this.longitude = longitude;
		this.status = GarageStatus.PENDING;
	}

	public void setStatus(GarageStatus status) {
		this.status = status;
	}

	public Long getId() { return id; }
	public UserAccount getAccount() { return account; }
	public String getName() { return name; }
	public String getAddress() { return address; }
	public String getPhone() { return phone; }
	public double getLatitude() { return latitude; }
	public double getLongitude() { return longitude; }
	public GarageStatus getStatus() { return status; }
}
