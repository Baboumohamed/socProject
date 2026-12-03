package tn.enicar.soc.rest_service.marketplace;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ListingImageRepository extends JpaRepository<ListingImage, Long> {
	List<ListingImage> findAllByListing_IdOrderByIsMainDescDisplayOrderAscIdAsc(Long listingId);
	List<ListingImage> findAllByListing_IdInOrderByIsMainDescDisplayOrderAscIdAsc(Collection<Long> listingIds);
	Optional<ListingImage> findByIdAndListing_Id(Long id, Long listingId);
	long countByListing_Id(Long listingId);
}

