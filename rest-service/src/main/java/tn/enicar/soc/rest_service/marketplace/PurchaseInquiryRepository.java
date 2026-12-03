package tn.enicar.soc.rest_service.marketplace;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PurchaseInquiryRepository extends JpaRepository<PurchaseInquiry, Long> {
	List<PurchaseInquiry> findAllByBuyer_IdOrderByCreatedAtDesc(Long buyerId);
	List<PurchaseInquiry> findAllByListing_Vehicle_Owner_IdOrderByCreatedAtDesc(Long sellerId);
	Optional<PurchaseInquiry> findByIdAndListing_Vehicle_Owner_Id(Long inquiryId, Long sellerId);
	boolean existsByBuyer_IdAndListing_Id(Long buyerId, Long listingId);
}
