package tn.enicar.soc.rest_service.vehicle;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {
	List<Vehicle> findAllByOwner_IdOrderByIdDesc(Long ownerId);
}
