package tn.enicar.soc.rest_service.booking;

import java.util.List;
import java.util.Optional;
import java.util.Collection;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import jakarta.persistence.LockModeType;
public interface InspectionTicketRepository extends JpaRepository<InspectionTicket, Long> {
	List<InspectionTicket> findAllByBuyer_IdOrderByCreatedAtDesc(Long buyerId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<InspectionTicket> findByIdAndBuyer_Id(Long id, Long buyerId);

	List<InspectionTicket> findAllByGarage_IdOrderByPreferredAtAsc(Long garageId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<InspectionTicket> findByIdAndGarage_Id(Long id, Long garageId);

	List<InspectionTicket> findAllByGarage_IdAndStatusIn(Long garageId, Collection<TicketStatus> statuses);

	boolean existsByVehicle_Id(Long vehicleId);

	List<InspectionTicket> findAllByListing_Vehicle_Owner_IdOrderByCreatedAtDesc(Long sellerId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<InspectionTicket> findByIdAndListing_Vehicle_Owner_Id(Long id, Long sellerId);

	List<InspectionTicket> findAllByIdIn(Collection<Long> ids);

	long countByStatus(TicketStatus status);
}
