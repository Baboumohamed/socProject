package tn.enicar.soc.rest_service.security;

import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;

@Component
public class JwtKeyProvider {

	private static final Logger logger = LoggerFactory.getLogger(JwtKeyProvider.class);
	private static final String KEY_ID = "autoinspect-rs256";

	private final RSAKey rsaJwk;
	private final JwtEncoder jwtEncoder;
	private final JwtDecoder jwtDecoder;

	public JwtKeyProvider(
			@Value("${autoinspect.jwt.private-key-pem:}") String privateKeyPem,
			@Value("${autoinspect.jwt.public-key-pem:}") String publicKeyPem,
			Environment environment) {
		RSAPublicKey publicKey;
		RSAPrivateKey privateKey;
		if (!privateKeyPem.isBlank() && !publicKeyPem.isBlank()) {
			publicKey = parsePublicKey(publicKeyPem);
			privateKey = parsePrivateKey(privateKeyPem);
		} else {
			if (environment.acceptsProfiles(Profiles.of("prod"))) {
				throw new IllegalStateException("AUTOINSPECT_JWT_PRIVATE_KEY_PEM and AUTOINSPECT_JWT_PUBLIC_KEY_PEM must be configured in prod profile");
			}
			logger.warn("No JWT RSA PEM keys configured; generating ephemeral 2048-bit dev RSA keypair");
			KeyPair pair = generateRsaKeyPair();
			publicKey = (RSAPublicKey) pair.getPublic();
			privateKey = (RSAPrivateKey) pair.getPrivate();
		}
		this.rsaJwk = new RSAKey.Builder(publicKey).privateKey(privateKey).keyID(KEY_ID).build();
		this.jwtEncoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(this.rsaJwk)));
		this.jwtDecoder = NimbusJwtDecoder.withPublicKey(publicKey).build();
	}

	public JwtEncoder encoder() {
		return jwtEncoder;
	}

	public JwtDecoder decoder() {
		return jwtDecoder;
	}

	public Map<String, Object> publicJwks() {
		return new JWKSet(rsaJwk.toPublicJWK()).toJSONObject();
	}

	private static KeyPair generateRsaKeyPair() {
		try {
			KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
			generator.initialize(2048);
			return generator.generateKeyPair();
		} catch (Exception ex) {
			throw new IllegalStateException("Unable to generate RSA keypair", ex);
		}
	}

	private static RSAPublicKey parsePublicKey(String pem) {
		try {
			String normalized = pem.replace("\\n", "\n")
					.replace("-----BEGIN PUBLIC KEY-----", "")
					.replace("-----END PUBLIC KEY-----", "")
					.replaceAll("\\s", "");
			byte[] der = Base64.getDecoder().decode(normalized);
			return (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(der));
		} catch (Exception ex) {
			throw new IllegalStateException("Invalid AUTOINSPECT_JWT_PUBLIC_KEY_PEM", ex);
		}
	}

	private static RSAPrivateKey parsePrivateKey(String pem) {
		try {
			String normalized = pem.replace("\\n", "\n")
					.replace("-----BEGIN PRIVATE KEY-----", "")
					.replace("-----END PRIVATE KEY-----", "")
					.replaceAll("\\s", "");
			byte[] der = Base64.getDecoder().decode(normalized);
			return (RSAPrivateKey) KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(der));
		} catch (Exception ex) {
			throw new IllegalStateException("Invalid AUTOINSPECT_JWT_PRIVATE_KEY_PEM", ex);
		}
	}
}

