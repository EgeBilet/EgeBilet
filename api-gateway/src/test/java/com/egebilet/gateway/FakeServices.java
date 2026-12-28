package com.egebilet.gateway;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** Gerçek servislerin yerine geçer: isteği geri yazar, identity gibi token üretir ve açık anahtarı sunar. */
final class FakeServices {

	private static final RSAKey KEY = newKey();

	private FakeServices() {
	}

	/** Yanıt: {@code servis|yöntem yol|Authorization|gövde}. */
	static String start(String name) throws IOException {
		HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
		server.createContext("/", exchange -> {
			String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
			respond(exchange, "text/plain", "%s|%s %s|%s|%s".formatted(name, exchange.getRequestMethod(),
					exchange.getRequestURI(), exchange.getRequestHeaders().getFirst("Authorization"), body));
		});
		server.createContext("/.well-known/jwks.json",
				exchange -> respond(exchange, "application/json", new JWKSet(KEY).toString()));
		server.start();
		return "http://localhost:" + server.getAddress().getPort();
	}

	static String validToken() {
		return token(KEY, Instant.now());
	}

	static String expiredToken() {
		return token(KEY, Instant.now().minus(Duration.ofHours(2)));
	}

	static String tokenSignedWithAnotherKey() {
		return token(newKey(), Instant.now());
	}

	private static String token(RSAKey key, Instant issuedAt) {
		JwtClaimsSet claims = JwtClaimsSet.builder()
			.subject("user-1")
			.claim("email", "user@egebilet.test")
			.claim("role", "USER")
			.issuedAt(issuedAt)
			.expiresAt(issuedAt.plus(Duration.ofHours(1)))
			.build();
		return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key))).encode(JwtEncoderParameters.from(claims))
			.getTokenValue();
	}

	private static RSAKey newKey() {
		try {
			return new RSAKeyGenerator(2048).keyIDFromThumbprint(true).generate();
		}
		catch (JOSEException ex) {
			throw new IllegalStateException(ex);
		}
	}

	private static void respond(HttpExchange exchange, String contentType, String body) throws IOException {
		byte[] response = body.getBytes(StandardCharsets.UTF_8);
		exchange.getResponseHeaders().set("Content-Type", contentType + ";charset=UTF-8");
		exchange.sendResponseHeaders(200, response.length);
		exchange.getResponseBody().write(response);
		exchange.close();
	}

}
