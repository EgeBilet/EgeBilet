package com.egebilet.identity.auth;

import java.time.Duration;
import java.time.Instant;

import com.egebilet.identity.user.User;

import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/** Token sözleşmesi: docs/mimari-akis.md, Güvenlik bölümü. */
@Service
class TokenService {

	static final Duration TTL = Duration.ofHours(1);

	private final JwtEncoder encoder;

	TokenService(JwtEncoder encoder) {
		this.encoder = encoder;
	}

	String issue(User user) {
		Instant now = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
			.subject(user.getId().toString())
			.claim("email", user.getEmail())
			.claim("role", user.getRole().name())
			.issuedAt(now)
			.expiresAt(now.plus(TTL))
			.build();
		return encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
	}

}
