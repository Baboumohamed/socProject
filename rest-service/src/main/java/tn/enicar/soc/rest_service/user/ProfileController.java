package tn.enicar.soc.rest_service.user;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import tn.enicar.soc.rest_service.security.RefreshTokenService;
import tn.enicar.soc.rest_service.user.AccountController.AccountResponse;

@RestController
@RequestMapping("/api/users")
public class ProfileController {

	private final AccountService accounts;
	private final RefreshTokenService refreshTokens;

	public ProfileController(AccountService accounts, RefreshTokenService refreshTokens) {
		this.accounts = accounts;
		this.refreshTokens = refreshTokens;
	}

	@GetMapping("/me")
	public AccountResponse me(@AuthenticationPrincipal UserAccount user) {
		return AccountResponse.from(user);
	}

	@PutMapping("/me")
	public AccountResponse updateMe(@AuthenticationPrincipal UserAccount user,
			@Valid @RequestBody UpdateProfileRequest request) {
		return AccountResponse.from(accounts.updateProfile(user, request.fullName(), request.phone()));
	}

	@PostMapping("/me/password")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void changePassword(@AuthenticationPrincipal UserAccount user,
			@Valid @RequestBody ChangePasswordRequest request) {
		accounts.changePassword(user, request.currentPassword(), request.newPassword());
		refreshTokens.revokeAllForUser(user.getId());
	}

	public record UpdateProfileRequest(
			@Size(max = 120) String fullName,
			@Size(max = 30) String phone) {
	}

	public record ChangePasswordRequest(
			@NotBlank @Size(max = 72) String currentPassword,
			@NotBlank @Size(min = 12, max = 72) String newPassword) {
	}
}

