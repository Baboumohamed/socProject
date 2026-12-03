package tn.enicar.soc.rest_service.user;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccountService {

	private final UserAccountRepository users;
	private final PasswordEncoder passwordEncoder;

	public AccountService(UserAccountRepository users, PasswordEncoder passwordEncoder) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional
	public UserAccount register(String email, String password, UserRole role) {
		return register(email, password, role, null, null);
	}

	@Transactional
	public UserAccount register(String email, String password, UserRole role, String fullName, String phone) {
		if (role == UserRole.ADMIN) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Administrator accounts are provisioned by configuration");
		}
		String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
		validatePasswordPolicy(password);
		if (users.existsByEmail(normalizedEmail)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists");
		}
		String cleanName = fullName == null || fullName.isBlank() ? null : fullName.trim();
		String cleanPhone = phone == null || phone.isBlank() ? null : phone.trim();
		return users.save(new UserAccount(normalizedEmail, passwordEncoder.encode(password), role, cleanName, cleanPhone));
	}

	@Transactional(readOnly = true)
	public UserAccount authenticate(String email, String password) {
		String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
		UserAccount account = users.findByEmail(normalizedEmail)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
		if (!passwordEncoder.matches(password, account.getPassword())) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
		}
		if (!account.isEnabled()) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account is suspended");
		}
		return account;
	}

	@Transactional
	public UserAccount updateProfile(UserAccount account, String fullName, String phone) {
		UserAccount managed = users.findById(account.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
		managed.updateProfile(
				fullName == null || fullName.isBlank() ? null : fullName.trim(),
				phone == null || phone.isBlank() ? null : phone.trim());
		return managed;
	}

	@Transactional
	public void changePassword(UserAccount account, String currentPassword, String newPassword) {
		UserAccount managed = users.findById(account.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
		if (!passwordEncoder.matches(currentPassword, managed.getPassword())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
		}
		validatePasswordPolicy(newPassword);
		managed.setPasswordHash(passwordEncoder.encode(newPassword));
	}

	public static void validatePasswordPolicy(String password) {
		if (password == null || password.length() < 12) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at least 12 characters");
		}
		if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password exceeds the supported length");
		}
	}
}
