package tn.enicar.soc.rest_service.user;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import jakarta.transaction.Transactional;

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
		if (role == UserRole.ADMIN) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Administrator accounts are provisioned by configuration");
		}
		String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
		if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password exceeds the supported length");
		}
		if (users.existsByEmail(normalizedEmail)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists");
		}
		return users.save(new UserAccount(normalizedEmail, passwordEncoder.encode(password), role));
	}
}
