package com.egebilet.identity.auth;

import java.util.Base64;

import com.egebilet.identity.TestcontainersConfiguration;
import com.egebilet.identity.user.Role;
import com.egebilet.identity.user.UserService;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class JwksTests {

	@LocalServerPort
	int port;

	@Autowired
	UserService users;

	@Autowired
	TokenService tokens;

	@Test
	void tokenYalnizcaJwksUcundakiAnahtarlaDogrulanir() {
		String token = tokens.issue(users.create("jwks@egebilet.test", "parola-1234", Role.USER));

		var decoder = NimbusJwtDecoder.withJwkSetUri(jwksUri()).build();
		assertThat(decoder.decode(token).getClaimAsString("email")).isEqualTo("jwks@egebilet.test");
	}

	@Test
	void ozelAnahtarDisariVerilmez() throws Exception {
		JWKSet keys = JWKSet.parse(RestClient.create().get().uri(jwksUri()).retrieve().body(String.class));

		assertThat(keys.getKeys()).singleElement().satisfies(key -> {
			assertThat(key.isPrivate()).isFalse();
			assertThat(key.getKeyID()).isNotBlank();
		});
	}

	@Test
	void ayniAnahtarHerAcilistaAyniKidiVerir() throws Exception {
		var original = new RSAKeyGenerator(2048).keyIDFromThumbprint(true).generate();
		String base64 = Base64.getEncoder().encodeToString(original.toPrivateKey().getEncoded());

		assertThat(JwtConfig.parse(base64)).isEqualTo(JwtConfig.parse(base64 + "\n"));
		assertThat(JwtConfig.parse(base64).getKeyID()).isEqualTo(original.getKeyID());
	}

	private String jwksUri() {
		return "http://localhost:" + port + "/.well-known/jwks.json";
	}

}
