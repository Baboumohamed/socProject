package tn.enicar.soc.rest_service.marketplace;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CarListingRepository extends JpaRepository<CarListing, Long> {
	List<CarListing> findAllByStatusOrderByCreatedAtDesc(ListingStatus status);
	List<CarListing> findAllByVehicle_Owner_IdOrderByCreatedAtDesc(Long sellerId);
	Optional<CarListing> findByIdAndVehicle_Owner_Id(Long id, Long sellerId);
	boolean existsByVehicle_Id(Long vehicleId);
	List<CarListing> findAllByIdIn(Collection<Long> ids);
	long countByStatus(ListingStatus status);
	boolean existsByVehicle_IdAndStatus(Long vehicleId, ListingStatus status);

	@Query("""
			select l from CarListing l join l.vehicle v
			where l.status = tn.enicar.soc.rest_service.marketplace.ListingStatus.AVAILABLE
			  and (:make = '' or lower(v.make) like concat('%', lower(:make), '%'))
			  and (:model = '' or lower(v.model) like concat('%', lower(:model), '%'))
			  and (:location = '' or lower(coalesce(l.city, v.location)) like concat('%', lower(:location), '%'))
			  and (:fuelType = '' or lower(v.fuelType) = lower(:fuelType))
			  and (:transmission = '' or lower(v.transmission) = lower(:transmission))
			  and (:minPrice is null or l.askingPrice >= :minPrice)
			  and (:maxPrice is null or l.askingPrice <= :maxPrice)
			  and (:maxMileage is null or v.mileage <= :maxMileage)
			  and (:accidentFree is null or v.accidentFree = :accidentFree)
			order by l.createdAt desc
			""")
	Page<CarListing> searchAvailable(
			@Param("make") String make,
			@Param("model") String model,
			@Param("location") String location,
			@Param("fuelType") String fuelType,
			@Param("transmission") String transmission,
			@Param("minPrice") BigDecimal minPrice,
			@Param("maxPrice") BigDecimal maxPrice,
			@Param("maxMileage") Integer maxMileage,
			@Param("accidentFree") Boolean accidentFree,
			Pageable pageable);
}
