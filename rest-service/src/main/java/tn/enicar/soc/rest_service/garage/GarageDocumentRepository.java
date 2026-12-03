package tn.enicar.soc.rest_service.garage;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface GarageDocumentRepository extends JpaRepository<GarageDocument, Long> {
	List<GarageDocument> findAllByGarage_IdOrderByIdAsc(Long garageId);
	Optional<GarageDocument> findByGarage_IdAndDocumentId(Long garageId, String documentId);
	boolean existsByGarage_IdAndDocumentId(Long garageId, String documentId);
	Optional<GarageDocument> findFirstByDocumentId(String documentId);
}

