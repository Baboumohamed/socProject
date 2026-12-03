package tn.enicar.soc.rest_service.user;

import java.util.Locale;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.enicar.soc.rest_service.security.JwtKeyProvider;
import tn.enicar.soc.rest_service.security.JwtTokenService;
import tn.enicar.soc.rest_service.security.LoginRateLimiter;
import tn.enicar.soc.rest_service.security.RefreshTokenService;

@RestController
@RequestMapping("/api/auth")
public class AccountController {

	public static final String REFRESH_COOKIE = "autoinspect_refresh";

	private final AccountService accounts;
	private final JwtTokenService jwtTokens;
	private final RefreshTokenService refreshTokens;
	private final JwtKeyProvider jwtKeys;
	private final LoginRateLimiter rateLimiter;
	private final boolean cookieSecure;

	public AccountController(AccountService accounts, JwtTokenService jwtTokens,
			RefreshTokenService refreshTokens, JwtKeyProvider jwtKeys, LoginRateLimiter rateLimiter,
			@Value("${autoinspect.auth.cookie-secure:false}") boolean cookieSecure) {
		this.accounts = accounts;
		this.jwtTokens = jwtTokens;
		this.refreshTokens = refreshTokens;
		this.jwtKeys = jwtKeys;
		this.rateLimiter = rateLimiter;
		this.cookieSecure = cookieSecure;
	}

	@PostMapping("/register")
	@ResponseStatus(HttpStatus.CREATED)
	public AccountResponse register(@Valid @RequestBody RegistrationRequest request) {
		UserAccount account = accounts.register(request.email(), request.password(), request.role(),
				request.fullName(), request.phone());
		return AccountResponse.from(account);
	}

	@PostMapping("/login")
	public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
		String key = clientIp(http) + "|" + request.email().trim().toLowerCase(Locale.ROOT);
		rateLimiter.checkAllowed(key);
		try {
			UserAccount user = accounts.authenticate(request.email(), request.password());
			rateLimiter.recordSuccess(key);
			String access = jwtTokens.issueAccessToken(user);
			String refresh = refreshTokens.issue(user);
			return ResponseEntity.ok()
					.header(HttpHeaders.SET_COOKIE, buildRefreshCookie(refresh, refreshTokens.getRefreshTokenTtlSeconds()).toString())
					.body(new AuthResponse(access, "Bearer", jwtTokens.getAccessTokenTtlSeconds(), refresh, AccountResponse.from(user)));
		} catch (ResponseStatusException ex) {
			if (ex.getStatusCode() == HttpStatus.UNAUTHORIZED) {
				rateLimiter.recordFailure(key);
			}
			throw ex;
		}
	}

	@PostMapping("/refresh")
	public ResponseEntity<AuthResponse> refresh(
			@CookieValue(name = REFRESH_COOKIE, required = false) String cookieToken,
			@RequestBody(required = false) RefreshRequest body) {
		String raw = cookieToken != null && !cookieToken.isBlank()
				? cookieToken
				: (body != null ? body.refreshToken() : null);
		var rotated = refreshTokens.rotate(raw);
		String access = jwtTokens.issueAccessToken(rotated.user());
		return ResponseEntity.ok()
				.header(HttpHeaders.SET_COOKIE, buildRefreshCookie(rotated.refreshToken(), refreshTokens.getRefreshTokenTtlSeconds()).toString())
				.body(new AuthResponse(access, "Bearer", jwtTokens.getAccessTokenTtlSeconds(),
						rotated.refreshToken(), AccountResponse.from(rotated.user())));
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout(
			@CookieValue(name = REFRESH_COOKIE, required = false) String cookieToken,
			@RequestBody(required = false) RefreshRequest body) {
		String raw = cookieToken != null && !cookieToken.isBlank()
				? cookieToken
				: (body != null ? body.refreshToken() : null);
		refreshTokens.revoke(raw);
		return ResponseEntity.noContent()
				.header(HttpHeaders.SET_COOKIE, buildRefreshCookie("", 0).toString())
				.build();
	}

	@GetMapping("/.well-known/jwks.json")
	public Map<String, Object> jwks() {
		return jwtKeys.publicJwks();
	}

	@GetMapping("/me")
	public AccountResponse current(@AuthenticationPrincipal UserAccount account) {
		return AccountResponse.from(account);
	}

	private ResponseCookie buildRefreshCookie(String value, long maxAgeSeconds) {
		return ResponseCookie.from(REFRESH_COOKIE, value)
				.httpOnly(true)
				.secure(cookieSecure)
				.sameSite("Strict")
				.path("/api/auth")
				.maxAge(maxAgeSeconds)
				.build();
	}

	private static String clientIp(HttpServletRequest request) {
		String forwarded = request.getHeader("X-Forwarded-For");
		if (forwarded != null && !forwarded.isBlank()) {
			return forwarded.split(",")[0].trim();
		}
		return request.getRemoteAddr();
	}

	public record RegistrationRequest(
			@NotBlank @Email @Size(max = 254) String email,
			@NotBlank @Size(min = 12, max = 72) String password,
			@NotNull UserRole role,
			@Size(max = 120) String fullName,
			@Size(max = 30) String phone) {
		public RegistrationRequest(String email, String password, UserRole role) {
			this(email, password, role, null, null);
		}
	}

	public record LoginRequest(
			@NotBlank @Email @Size(max = 254) String email,
			@NotBlank @Size(max = 72) String password) {
	}

	public record RefreshRequest(String refreshToken) {
	}

	public record AccountResponse(Long id, String email, UserRole role, String fullName, String phone, boolean enabled) {
		public static AccountResponse from(UserAccount account) {
			return new AccountResponse(account.getId(), account.getEmail(), account.getRole(),
					account.getFullName(), account.getPhone(), account.isEnabled());
		}
	}

	public record AuthResponse(String accessToken, String tokenType, long expiresIn,
			String refreshToken, AccountResponse user) {
	}
}
