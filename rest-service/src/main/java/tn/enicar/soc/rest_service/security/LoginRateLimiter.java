package tn.enicar.soc.rest_service.security;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class LoginRateLimiter {

	private static final int MAX_TRACKED_KEYS = 10_000;
	private final int maxAttempts;
	private final long lockoutSeconds;
	private final Map<String, AttemptWindow> attempts = new ConcurrentHashMap<>();

	public LoginRateLimiter(
			@Value("${autoinspect.auth.login-max-attempts:5}") int maxAttempts,
			@Value("${autoinspect.auth.login-lockout-seconds:900}") long lockoutSeconds) {
		this.maxAttempts = maxAttempts;
		this.lockoutSeconds = lockoutSeconds;
	}

	public void checkAllowed(String key) {
		AttemptWindow window = attempts.get(key);
		if (window == null) {
			return;
		}
		Instant now = Instant.now();
		if (window.lockedUntil != null && window.lockedUntil.isAfter(now)) {
			throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
					"Too many failed login attempts. Try again later.");
		}
	}

	public void recordFailure(String key) {
		if (attempts.size() > MAX_TRACKED_KEYS) {
			attempts.clear();
		}
		Instant now = Instant.now();
		attempts.compute(key, (k, existing) -> {
			if (existing == null || existing.windowExpiresAt.isBefore(now)) {
				return new AttemptWindow(1, now.plusSeconds(lockoutSeconds), maxAttempts <= 1 ? now.plusSeconds(lockoutSeconds) : null);
			}
			int count = existing.count + 1;
			Instant lockedUntil = count >= maxAttempts ? now.plusSeconds(lockoutSeconds) : existing.lockedUntil;
			return new AttemptWindow(count, existing.windowExpiresAt, lockedUntil);
		});
	}

	public void recordSuccess(String key) {
		attempts.remove(key);
	}

	private record AttemptWindow(int count, Instant windowExpiresAt, Instant lockedUntil) {}
}

