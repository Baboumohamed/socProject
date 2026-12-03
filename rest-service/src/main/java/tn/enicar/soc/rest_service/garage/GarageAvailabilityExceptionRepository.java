package tn.enicar.soc.rest_service.garage;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface GarageAvailabilityExceptionRepository extends JpaRepository<GarageAvailabilityException, Long> {
	List<GarageAvailabilityException> findAllByGarage_IdOrderByExceptionDateAsc(Long garageId);
	Optional<GarageAvailabilityException> findByGarage_IdAndExceptionDate(Long garageId, LocalDate date);
	Optional<GarageAvailabilityException> findByIdAndGarage_Id(Long id, Long garageId);
}

