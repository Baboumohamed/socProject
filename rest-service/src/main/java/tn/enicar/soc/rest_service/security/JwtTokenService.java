package tn.enicar.soc.rest_service.security;

import java.time.Instant;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import tn.enicar.soc.rest_service.user.UserAccount;

@Service
public class JwtTokenService {

	private final JwtKeyProvider keys;
	private final long accessTokenTtlSeconds;

	public JwtTokenService(JwtKeyProvider keys,
			@Value("${autoinspect.auth.access-token-ttl-seconds:900}") long accessTokenTtlSeconds) {
		this.keys = keys;
		this.accessTokenTtlSeconds = accessTokenTtlSeconds;
	}

	public String issueAccessToken(UserAccount user) {
		Instant now = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer("autoinspect")
				.issuedAt(now)
				.expiresAt(now.plusSeconds(accessTokenTtlSeconds))
				.subject(user.getId().toString())
				.id(UUID.randomUUID().toString())
				.claim("email", user.getEmail())
				.claim("role", user.getRole().name())
				.build();
		JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).keyId("autoinspect-rs256").build();
		return keys.encoder().encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
	}

	public long getAccessTokenTtlSeconds() {
		return accessTokenTtlSeconds;
	}
}

