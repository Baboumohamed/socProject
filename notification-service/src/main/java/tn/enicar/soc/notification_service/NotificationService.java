package tn.enicar.soc.notification_service;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Service
public class NotificationService {

	private record StreamTicket(Long userId, Instant expiresAt) {}

	private final NotificationRepository repository;
	private final Map<Long, CopyOnWriteArrayList<SseEmitter>> emitters = new ConcurrentHashMap<>();
	private final Map<String, StreamTicket> streamTickets = new ConcurrentHashMap<>();

	public NotificationService(NotificationRepository repository) {
		this.repository = repository;
	}

	@Transactional
	public Notification createAndPush(Long userId, String eventId, Long ticketId, String type,
			String title, String message) {
		if (eventId != null && !eventId.isBlank() && repository.existsByUserIdAndEventId(userId, eventId)) {
			return null;
		}
		Notification saved;
		try {
			saved = repository.saveAndFlush(new Notification(userId,
					eventId == null || eventId.isBlank() ? null : eventId,
					ticketId, type, title, message));
		} catch (DataIntegrityViolationException duplicate) {
			return null;
		}
		pushSse(userId, NotificationDto.from(saved));
		return saved;
	}

	@Transactional(readOnly = true)
	public NotificationListResponse list(Long userId, boolean unreadOnly) {
		List<Notification> items = unreadOnly
				? repository.findAllByUserIdAndReadFalseOrderByCreatedAtDesc(userId)
				: repository.findAllByUserIdOrderByCreatedAtDesc(userId);
		long unreadCount = repository.countByUserIdAndReadFalse(userId);
		return new NotificationListResponse(unreadCount, items.stream().map(NotificationDto::from).toList());
	}

	@Transactional
	public NotificationDto markRead(Long userId, Long id) {
		Notification n = repository.findByIdAndUserId(id, userId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
		n.markRead();
		return NotificationDto.from(n);
	}

	@Transactional
	public Map<String, Integer> markAllRead(Long userId) {
		List<Notification> unread = repository.findAllByUserIdAndReadFalseOrderByCreatedAtDesc(userId);
		unread.forEach(Notification::markRead);
		return Map.of("markedRead", unread.size());
	}

	public String issueStreamTicket(Long userId) {
		Instant now = Instant.now();
		streamTickets.entrySet().removeIf(e -> e.getValue().expiresAt().isBefore(now));
		String token = UUID.randomUUID().toString();
		streamTickets.put(token, new StreamTicket(userId, now.plusSeconds(60)));
		return token;
	}

	public SseEmitter openStream(String ticketToken) {
		StreamTicket ticket = ticketToken == null ? null : streamTickets.remove(ticketToken);
		if (ticket == null || ticket.expiresAt().isBefore(Instant.now())) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired SSE stream ticket");
		}
		Long userId = ticket.userId();
		SseEmitter emitter = new SseEmitter(0L);
		emitters.computeIfAbsent(userId, k -> new CopyOnWriteArrayList<>()).add(emitter);
		emitter.onCompletion(() -> removeEmitter(userId, emitter));
		emitter.onTimeout(() -> removeEmitter(userId, emitter));
		emitter.onError(ex -> removeEmitter(userId, emitter));
		try {
			emitter.send(SseEmitter.event().name("connected").data(Map.of("userId", userId)));
		} catch (IOException ex) {
			removeEmitter(userId, emitter);
		}
		return emitter;
	}

	private void pushSse(Long userId, NotificationDto dto) {
		var list = emitters.get(userId);
		if (list == null || list.isEmpty()) {
			return;
		}
		for (SseEmitter emitter : list) {
			try {
				emitter.send(SseEmitter.event().name("notification").id(String.valueOf(dto.id())).data(dto));
			} catch (IOException ex) {
				removeEmitter(userId, emitter);
			}
		}
	}

	private void removeEmitter(Long userId, SseEmitter emitter) {
		var list = emitters.get(userId);
		if (list != null) {
			list.remove(emitter);
		}
	}

	public record NotificationDto(Long id, Long userId, String eventId, Long ticketId, String type,
			String title, String message, boolean read, java.time.OffsetDateTime createdAt) {
		static NotificationDto from(Notification n) {
			return new NotificationDto(n.getId(), n.getUserId(), n.getEventId(), n.getTicketId(),
					n.getType(), n.getTitle(), n.getMessage(), n.isRead(), n.getCreatedAt());
		}
	}

	public record NotificationListResponse(long unreadCount, List<NotificationDto> items) {
	}
}
