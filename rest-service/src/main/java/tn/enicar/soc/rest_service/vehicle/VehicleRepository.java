package tn.enicar.soc.rest_service.vehicle;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {
	List<Vehicle> findAllByOwner_IdOrderByIdDesc(Long ownerId);
	Page<Vehicle> findAllByOwner_IdOrderByIdDesc(Long ownerId, Pageable pageable);
	Optional<Vehicle> findByIdAndOwner_Id(Long id, Long ownerId);
	boolean existsByRegistrationNumber(String registrationNumber);
	boolean existsByRegistrationNumberAndIdNot(String registrationNumber, Long id);
}
