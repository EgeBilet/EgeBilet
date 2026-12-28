package com.egebilet.ornek;

import java.time.Duration;
import java.time.Instant;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringJUnitWebConfig(SecurityConfigTests.App.class)
class SecurityConfigTests {

	static final RSAKey KEY = newKey();

	@Autowired
	WebApplicationContext context;

	MockMvc mvc;

	@BeforeEach
	void setUp() {
		mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
	}

	@Test
	void acikUcTokensizCalisir() throws Exception {
		call(HttpMethod.GET, "/api/v1/events", null).andExpect(status().isOk());
	}

	@Test
	void tokenYoksaVeyaBozuksa401() throws Exception {
		expect401(null);
		expect401("bozuk.token.degeri");
	}

	@Test
	void suresiDolmusToken401() throws Exception {
		expect401(token(KEY, "ORGANIZER", Instant.now().minus(Duration.ofHours(2))));
	}

	@Test
	void baskaAnahtarlaImzalanmisToken401() throws Exception {
		expect401(token(newKey(), "ORGANIZER", Instant.now()));
	}

	@Test
	void rolEksikse403() throws Exception {
		call(HttpMethod.POST, "/api/v1/events", token(KEY, "USER", Instant.now())).andExpect(status().isForbidden())
			.andExpect(jsonPath("$.code").value("FORBIDDEN"))
			.andExpect(jsonPath("$.correlationId").isNotEmpty());
	}

	@Test
	void dogruRolleKullaniciKimligiTokendanOkunur() throws Exception {
		call(HttpMethod.POST, "/api/v1/events", token(KEY, "ORGANIZER", Instant.now())).andExpect(status().isOk())
			.andExpect(content().string("user-1"));
	}

	private void expect401(String token) throws Exception {
		call(HttpMethod.POST, "/api/v1/events", token).andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
			.andExpect(jsonPath("$.correlationId").isNotEmpty());
	}

	private ResultActions call(HttpMethod method, String path, String token) throws Exception {
		var request = request(method, path);
		if (token != null) {
			request.header("Authorization", "Bearer " + token);
		}
		return mvc.perform(request);
	}

	private static String token(RSAKey key, String role, Instant issuedAt) {
		var claims = JwtClaimsSet.builder()
			.subject("user-1")
			.claim("email", "a@egebilet.test")
			.claim("role", role)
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
		catch (Exception ex) {
			throw new IllegalStateException(ex);
		}
	}

	@Configuration
	@EnableWebMvc
	@EnableWebSecurity
	@Import(SecurityConfig.class)
	static class App {

		// Gerçek serviste bunu application.properties içindeki jwk-set-uri sağlar.
		@Bean
		JwtDecoder jwtDecoder() throws Exception {
			return NimbusJwtDecoder.withPublicKey(KEY.toRSAPublicKey()).build();
		}

		@Bean
		EventsController eventsController() {
			return new EventsController();
		}

	}

	@RestController
	static class EventsController {

		@GetMapping("/api/v1/events")
		String list() {
			return "liste";
		}

		@PostMapping("/api/v1/events")
		String create(@AuthenticationPrincipal Jwt user) {
			return user.getSubject();
		}

	}

}
