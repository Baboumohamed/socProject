package tn.enicar.soc.rest_service.security;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import tn.enicar.soc.rest_service.user.UserAccount;

@Entity
@Table(name = "refresh_tokens")
public class RefreshToken {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private UserAccount user;

	@Column(nullable = false, unique = true, length = 64)
	private String tokenHash;

	@Column(nullable = false, length = 64)
	private String familyId;

	@Column(nullable = false)
	private OffsetDateTime expiresAt;

	private OffsetDateTime revokedAt;

	@Column(length = 64)
	private String replacedByHash;

	@Column(nullable = false, updatable = false)
	private OffsetDateTime createdAt = OffsetDateTime.now();

	protected RefreshToken() {
	}

	public RefreshToken(UserAccount user, String tokenHash, String familyId, OffsetDateTime expiresAt) {
		this.user = user;
		this.tokenHash = tokenHash;
		this.familyId = familyId;
		this.expiresAt = expiresAt;
	}

	public Long getId() {
		return id;
	}

	public UserAccount getUser() {
		return user;
	}

	public String getTokenHash() {
		return tokenHash;
	}

	public String getFamilyId() {
		return familyId;
	}

	public OffsetDateTime getExpiresAt() {
		return expiresAt;
	}

	public OffsetDateTime getRevokedAt() {
		return revokedAt;
	}

	public void revoke(OffsetDateTime when, String replacedByHash) {
		this.revokedAt = when;
		this.replacedByHash = replacedByHash;
	}

	public boolean isActive(OffsetDateTime now) {
		return revokedAt == null && expiresAt.isAfter(now);
	}
}

