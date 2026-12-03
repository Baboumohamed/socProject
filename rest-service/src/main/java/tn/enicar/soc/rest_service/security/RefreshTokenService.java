package tn.enicar.soc.rest_service.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tn.enicar.soc.rest_service.user.UserAccount;

@Service
public class RefreshTokenService {

	private static final SecureRandom RANDOM = new SecureRandom();
	private final RefreshTokenRepository tokens;
	private final long refreshTokenTtlDays;

	public RefreshTokenService(RefreshTokenRepository tokens,
			@Value("${autoinspect.auth.refresh-token-ttl-days:7}") long refreshTokenTtlDays) {
		this.tokens = tokens;
		this.refreshTokenTtlDays = refreshTokenTtlDays;
	}

	@Transactional
	public String issue(UserAccount user) {
		return issueInFamily(user, UUID.randomUUID().toString());
	}

	@Transactional(noRollbackFor = ResponseStatusException.class)
	public RotationResult rotate(String rawToken) {
		if (rawToken == null || rawToken.isBlank()) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token is required");
		}
		String hash = sha256(rawToken);
		RefreshToken existing = tokens.findByTokenHash(hash)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token"));
		OffsetDateTime now = OffsetDateTime.now();
		if (existing.getRevokedAt() != null) {
			// Reuse of an already-rotated token invalidates the entire session family.
			tokens.revokeFamily(existing.getFamilyId(), now);
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token has been revoked");
		}
		if (!existing.getExpiresAt().isAfter(now)) {
			existing.revoke(now, null);
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token has expired");
		}
		UserAccount user = existing.getUser();
		if (!user.isEnabled()) {
			tokens.revokeAllForUser(user.getId(), now);
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account is suspended");
		}
		String nextRaw = generateRawToken();
		String nextHash = sha256(nextRaw);
		existing.revoke(now, nextHash);
		tokens.save(new RefreshToken(user, nextHash, existing.getFamilyId(), now.plusDays(refreshTokenTtlDays)));
		return new RotationResult(user, nextRaw);
	}

	@Transactional
	public void revoke(String rawToken) {
		if (rawToken == null || rawToken.isBlank()) {
			return;
		}
		tokens.findByTokenHash(sha256(rawToken)).ifPresent(token -> {
			if (token.getRevokedAt() == null) {
				token.revoke(OffsetDateTime.now(), null);
			}
		});
	}

	@Transactional
	public void revokeAllForUser(Long userId) {
		tokens.revokeAllForUser(userId, OffsetDateTime.now());
	}

	public long getRefreshTokenTtlSeconds() {
		return refreshTokenTtlDays * 86_400L;
	}

	private String issueInFamily(UserAccount user, String familyId) {
		String raw = generateRawToken();
		tokens.save(new RefreshToken(user, sha256(raw), familyId, OffsetDateTime.now().plusDays(refreshTokenTtlDays)));
		return raw;
	}

	private static String generateRawToken() {
		byte[] bytes = new byte[32];
		RANDOM.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	private static String sha256(String value) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		} catch (Exception ex) {
			throw new IllegalStateException("SHA-256 unavailable", ex);
		}
	}

	public record RotationResult(UserAccount user, String refreshToken) {}
}

