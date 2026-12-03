package tn.enicar.soc.rest_service.garage;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface GarageAvailabilityScheduleRepository extends JpaRepository<GarageAvailabilitySchedule, Long> {
	List<GarageAvailabilitySchedule> findAllByGarage_IdOrderByDayOfWeekAsc(Long garageId);
	Optional<GarageAvailabilitySchedule> findByGarage_IdAndDayOfWeek(Long garageId, short dayOfWeek);
	void deleteAllByGarage_Id(Long garageId);
}

