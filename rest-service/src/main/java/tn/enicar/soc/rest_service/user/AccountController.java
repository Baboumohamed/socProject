package tn.enicar.soc.rest_service.user;

import org.springframework.http.HttpStatus;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/auth")
public class AccountController {

	private final AccountService accounts;

	public AccountController(AccountService accounts) {
		this.accounts = accounts;
	}

	@PostMapping("/register")
	@ResponseStatus(HttpStatus.CREATED)
	public AccountResponse register(@Valid @RequestBody RegistrationRequest request) {
		UserAccount account = accounts.register(request.email(), request.password(), request.role());
		return new AccountResponse(account.getId(), account.getEmail(), account.getRole());
	}

	@GetMapping("/me")
	public AccountResponse current(@AuthenticationPrincipal UserAccount account) {
		return new AccountResponse(account.getId(), account.getEmail(), account.getRole());
	}

	@GetMapping("/csrf")
	public CsrfResponse csrf(CsrfToken token) {
		return new CsrfResponse(token.getToken());
	}

	public record RegistrationRequest(
			@NotBlank @Email @Size(max = 254) String email,
			@NotBlank @Size(min = 12, max = 72) String password,
			@jakarta.validation.constraints.NotNull UserRole role) {
	}

	public record AccountResponse(Long id, String email, UserRole role) {
	}

	public record CsrfResponse(String token) {
	}
}
