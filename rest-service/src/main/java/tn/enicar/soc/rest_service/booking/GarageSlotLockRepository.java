package tn.enicar.soc.rest_service.booking;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.enicar.soc.rest_service.booking.GarageSlotLock.GarageSlotLockId;

public interface GarageSlotLockRepository extends JpaRepository<GarageSlotLock, GarageSlotLockId> {
	void deleteAllByTicketId(Long ticketId);
	List<GarageSlotLock> findAllById_GarageIdAndId_SlotBucketBetween(
			Long garageId, OffsetDateTime from, OffsetDateTime to);
}
