package tn.enicar.soc.notification_service;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
	List<Notification> findAllByUserIdOrderByCreatedAtDesc(Long userId);
	List<Notification> findAllByUserIdAndReadFalseOrderByCreatedAtDesc(Long userId);
	Optional<Notification> findByIdAndUserId(Long id, Long userId);
	long countByUserIdAndReadFalse(Long userId);
	boolean existsByUserIdAndEventId(Long userId, String eventId);
}
