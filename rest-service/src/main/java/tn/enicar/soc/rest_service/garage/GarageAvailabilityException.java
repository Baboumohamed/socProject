package tn.enicar.soc.rest_service.garage;

import java.time.LocalDate;
import java.time.LocalTime;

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
@Table(name = "garage_availability_exceptions")
public class GarageAvailabilityException {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "garage_id", nullable = false)
	private Garage garage;

	@Column(nullable = false)
	private LocalDate exceptionDate;

	@Column(nullable = false)
	private boolean closed = true;

	private LocalTime startTime;

	private LocalTime endTime;

	@Column(length = 255)
	private String reason;

	protected GarageAvailabilityException() {
	}

	public GarageAvailabilityException(Garage garage, LocalDate exceptionDate, boolean closed,
			LocalTime startTime, LocalTime endTime, String reason) {
		this.garage = garage;
		this.exceptionDate = exceptionDate;
		this.closed = closed;
		this.startTime = startTime;
		this.endTime = endTime;
		this.reason = reason;
	}

	public Long getId() { return id; }
	public Garage getGarage() { return garage; }
	public LocalDate getExceptionDate() { return exceptionDate; }
	public boolean isClosed() { return closed; }
	public LocalTime getStartTime() { return startTime; }
	public LocalTime getEndTime() { return endTime; }
	public String getReason() { return reason; }
}

