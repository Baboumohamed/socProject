package tn.enicar.soc.notification_service;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "notifications")
public class Notification {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private Long userId;

	@Column(length = 120)
	private String eventId;

	private Long ticketId;

	@Column(nullable = false, length = 60)
	private String type;

	@Column(nullable = false, length = 180)
	private String title;

	@Column(nullable = false, length = 1000)
	private String message;

	@Column(name = "is_read", nullable = false)
	private boolean read = false;

	@Column(nullable = false, updatable = false)
	private OffsetDateTime createdAt = OffsetDateTime.now();

	protected Notification() {
	}

	public Notification(Long userId, String eventId, Long ticketId, String type, String title, String message) {
		this.userId = userId;
		this.eventId = eventId;
		this.ticketId = ticketId;
		this.type = type;
		this.title = title;
		this.message = message;
		this.read = false;
		this.createdAt = OffsetDateTime.now();
	}

	public void markRead() {
		this.read = true;
	}

	public Long getId() { return id; }
	public Long getUserId() { return userId; }
	public String getEventId() { return eventId; }
	public Long getTicketId() { return ticketId; }
	public String getType() { return type; }
	public String getTitle() { return title; }
	public String getMessage() { return message; }
	public boolean isRead() { return read; }
	public OffsetDateTime getCreatedAt() { return createdAt; }
}
