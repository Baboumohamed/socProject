package tn.enicar.soc.rest_service.vehicle;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VehicleImageRepository extends JpaRepository<VehicleImage, Long> {
	List<VehicleImage> findAllByVehicle_IdOrderByDisplayOrderAscIdAsc(Long vehicleId);
	List<VehicleImage> findAllByVehicle_IdInOrderByDisplayOrderAscIdAsc(Collection<Long> vehicleIds);
	Optional<VehicleImage> findByVehicle_IdAndDocumentId(Long vehicleId, String documentId);
	boolean existsByVehicle_IdAndDocumentId(Long vehicleId, String documentId);
	Optional<VehicleImage> findFirstByDocumentId(String documentId);
}

