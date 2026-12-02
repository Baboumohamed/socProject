package tn.enicar.soc.rest_service.marketplace;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CarListingRepository extends JpaRepository<CarListing, Long> {
	List<CarListing> findAllByStatusOrderByCreatedAtDesc(ListingStatus status);
	List<CarListing> findAllByVehicle_Owner_IdOrderByCreatedAtDesc(Long sellerId);
	Optional<CarListing> findByIdAndVehicle_Owner_Id(Long id, Long sellerId);
	boolean existsByVehicle_Id(Long vehicleId);
}
