package tn.enicar.soc.notification_service;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@RestController
public class NotificationController {

	private final NotificationService notifications;

	public NotificationController(NotificationService notifications) {
		this.notifications = notifications;
	}

	@GetMapping("/api/notifications")
	public NotificationService.NotificationListResponse list(@AuthenticationPrincipal Jwt jwt,
			@RequestParam(defaultValue = "false") boolean unreadOnly) {
		Long userId = Long.parseLong(jwt.getSubject());
		return notifications.list(userId, unreadOnly);
	}

	@PostMapping("/api/notifications/{id}/read")
	public NotificationService.NotificationDto markRead(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
		Long userId = Long.parseLong(jwt.getSubject());
		return notifications.markRead(userId, id);
	}

	@PostMapping("/api/notifications/read-all")
	public Map<String, Integer> markAllRead(@AuthenticationPrincipal Jwt jwt) {
		Long userId = Long.parseLong(jwt.getSubject());
		return notifications.markAllRead(userId);
	}

	@PostMapping("/api/notifications/stream-ticket")
	public Map<String, String> streamTicket(@AuthenticationPrincipal Jwt jwt) {
		Long userId = Long.parseLong(jwt.getSubject());
		return Map.of("ticket", notifications.issueStreamTicket(userId));
	}

	@GetMapping(value = "/api/notifications/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
	public SseEmitter stream(@RequestParam String ticket) {
		return notifications.openStream(ticket);
	}

	@PostMapping("/api/internal/notifications")
	@ResponseStatus(HttpStatus.CREATED)
	public Map<String, Object> createInternal(@Valid @RequestBody InternalNotificationRequest req) {
		Notification created = notifications.createAndPush(req.userId(), req.eventId(), req.ticketId(),
				req.type(), req.title(), req.message());
		return Map.of("created", created != null);
	}

	public record InternalNotificationRequest(
			@NotNull Long userId,
			String eventId,
			Long ticketId,
			@NotBlank String type,
			@NotBlank String title,
			@NotBlank String message) {
	}
}
