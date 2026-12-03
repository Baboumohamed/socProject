package tn.enicar.soc.rest_service.booking;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketAssignmentRepository extends JpaRepository<TicketAssignment, Long> {
	Optional<TicketAssignment> findByTicket_IdAndActiveTrue(Long ticketId);
	List<TicketAssignment> findAllByTicket_IdOrderByAssignedAtDesc(Long ticketId);
}

