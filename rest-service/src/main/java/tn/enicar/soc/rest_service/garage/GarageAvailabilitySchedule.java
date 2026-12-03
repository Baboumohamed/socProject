package tn.enicar.soc.rest_service.garage;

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
@Table(name = "garage_availability_schedules")
public class GarageAvailabilitySchedule {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "garage_id", nullable = false)
	private Garage garage;

	@Column(nullable = false)
	private short dayOfWeek;

	@Column(nullable = false)
	private LocalTime startTime;

	@Column(nullable = false)
	private LocalTime endTime;

	@Column(nullable = false)
	private int slotDurationMinutes = 60;

	@Column(nullable = false)
	private boolean active = true;

	protected GarageAvailabilitySchedule() {
	}

	public GarageAvailabilitySchedule(Garage garage, short dayOfWeek, LocalTime startTime, LocalTime endTime,
			int slotDurationMinutes, boolean active) {
		this.garage = garage;
		this.dayOfWeek = dayOfWeek;
		this.startTime = startTime;
		this.endTime = endTime;
		this.slotDurationMinutes = slotDurationMinutes;
		this.active = active;
	}

	public void update(LocalTime startTime, LocalTime endTime, int slotDurationMinutes, boolean active) {
		this.startTime = startTime;
		this.endTime = endTime;
		this.slotDurationMinutes = slotDurationMinutes;
		this.active = active;
	}

	public Long getId() { return id; }
	public Garage getGarage() { return garage; }
	public short getDayOfWeek() { return dayOfWeek; }
	public LocalTime getStartTime() { return startTime; }
	public LocalTime getEndTime() { return endTime; }
	public int getSlotDurationMinutes() { return slotDurationMinutes; }
	public boolean isActive() { return active; }
}

