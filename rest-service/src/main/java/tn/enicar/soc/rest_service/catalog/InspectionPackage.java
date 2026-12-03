package tn.enicar.soc.rest_service.catalog;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "inspection_packages")
public class InspectionPackage {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 40)
	private String code;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(nullable = false, length = 1000)
	private String description;

	@Column(nullable = false, precision = 10, scale = 2)
	private BigDecimal price;

	@Column(nullable = false)
	private int estimatedMinutes;

	@Column(nullable = false)
	private boolean active = true;

	protected InspectionPackage() {
	}

	public InspectionPackage(String code, String name, String description, BigDecimal price, int estimatedMinutes) {
		this.code = code;
		this.name = name;
		this.description = description;
		this.price = price;
		this.estimatedMinutes = estimatedMinutes;
		this.active = true;
	}

	public void update(String name, String description, BigDecimal price, int estimatedMinutes, boolean active) {
		this.name = name;
		this.description = description;
		this.price = price;
		this.estimatedMinutes = estimatedMinutes;
		this.active = active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}

	public Long getId() { return id; }
	public String getCode() { return code; }
	public String getName() { return name; }
	public String getDescription() { return description; }
	public BigDecimal getPrice() { return price; }
	public int getEstimatedMinutes() { return estimatedMinutes; }
	public boolean isActive() { return active; }
}
