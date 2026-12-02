package tn.enicar.soc.rest_service.user;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminAccountBootstrap implements CommandLineRunner {

	private final Environment environment;
	private final UserAccountRepository users;
	private final PasswordEncoder passwordEncoder;

	public AdminAccountBootstrap(Environment environment, UserAccountRepository users,
			PasswordEncoder passwordEncoder) {
		this.environment = environment;
		this.users = users;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	public void run(String... args) {
		String email = environment.getProperty("AUTOINSPECT_ADMIN_EMAIL");
		String password = environment.getProperty("AUTOINSPECT_ADMIN_PASSWORD");
		if ((email == null) != (password == null)) {
			throw new IllegalStateException("Configure both AUTOINSPECT_ADMIN_EMAIL and AUTOINSPECT_ADMIN_PASSWORD");
		}
		if (email == null) return;
		if (password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new IllegalStateException("Configured administrator password must be 12-72 UTF-8 bytes");
		}
		String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
		if (!users.existsByEmail(normalizedEmail)) {
			users.save(new UserAccount(normalizedEmail, passwordEncoder.encode(password), UserRole.ADMIN));
		}
	}
}
