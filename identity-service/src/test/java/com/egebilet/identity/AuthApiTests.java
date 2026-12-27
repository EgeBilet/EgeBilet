package com.egebilet.identity;

import java.time.Duration;

import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.jwk.RSAKey;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class AuthApiTests {

	@Autowired
	MockMvc mvc;

	@Autowired
	RSAKey signingKey;

	@Test
	void kayitVeGirisSozlesmedekiTokeniDoner() throws Exception {
		String userId = JsonPath.read(body(register("yeni@egebilet.test", "ORGANIZER").andExpect(status().isCreated())),
				"$.userId");

		String login = body(login("Yeni@EgeBilet.test", "parola-1234").andExpect(status().isOk())
			.andExpect(jsonPath("$.expiresIn").value(3600)));

		Jwt token = NimbusJwtDecoder.withPublicKey(signingKey.toRSAPublicKey())
			.build()
			.decode(JsonPath.read(login, "$.accessToken"));
		assertThat(token.getHeaders()).containsEntry("alg", "RS256").containsEntry("kid", signingKey.getKeyID());
		assertThat(token.getSubject()).isEqualTo(userId);
		assertThat(token.getClaimAsString("email")).isEqualTo("yeni@egebilet.test");
		assertThat(token.getClaimAsString("role")).isEqualTo("ORGANIZER");
		assertThat(Duration.between(token.getIssuedAt(), token.getExpiresAt())).isEqualTo(Duration.ofHours(1));
	}

	@Test
	void ayniEposta409Alir() throws Exception {
		register("tekrar@egebilet.test", "USER").andExpect(status().isCreated());
		register("TEKRAR@egebilet.test", "USER").andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("EMAIL_TAKEN"))
			.andExpect(jsonPath("$.correlationId").isNotEmpty());
	}

	@Test
	void yanlisParolaVeOlmayanEpostaAyniYanitiAlir() throws Exception {
		register("var@egebilet.test", "USER").andExpect(status().isCreated());
		String wrong = body(login("var@egebilet.test", "yanlis-parola").andExpect(status().isUnauthorized()));
		String missing = body(login("yok@egebilet.test", "yanlis-parola").andExpect(status().isUnauthorized()));
		assertThat((String) JsonPath.read(wrong, "$.code")).isEqualTo("BAD_CREDENTIALS");
		assertThat((String) JsonPath.read(wrong, "$.message")).isEqualTo(JsonPath.read(missing, "$.message"));
		assertThat((String) JsonPath.read(wrong, "$.code")).isEqualTo(JsonPath.read(missing, "$.code"));
	}

	@Test
	void giriste72BayttanUzunParolaHataVermez401Doner() throws Exception {
		register("uzun@egebilet.test", "USER").andExpect(status().isCreated());
		login("uzun@egebilet.test", "a".repeat(200)).andExpect(status().isUnauthorized());
	}

	@ParameterizedTest
	@ValueSource(strings = { "{}", "{bozuk",
			"{\"email\":\"gecersiz\",\"password\":\"parola-1234\",\"role\":\"USER\"}",
			"{\"email\":\"a@egebilet.test\",\"password\":\"kisa\",\"role\":\"USER\"}",
			"{\"email\":\"a@egebilet.test\",\"password\":\"parola-1234\"}",
			"{\"email\":\"a@egebilet.test\",\"password\":\"parola-1234\",\"role\":\"ADMIN\"}",
			// 40 karakter ama 80 bayt
			"{\"email\":\"a@egebilet.test\",\"password\":\"şşşşşşşşşşşşşşşşşşşşşşşşşşşşşşşşşşşşşşşş\",\"role\":\"USER\"}" })
	void gecersizKayit400Alir(String json) throws Exception {
		send("/api/v1/auth/register", json).andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("VALIDATION"))
			.andExpect(jsonPath("$.message").isNotEmpty());
	}

	@Test
	void uclarOpenApideGorunur() throws Exception {
		mvc.perform(get("/v3/api-docs"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.paths['/api/v1/auth/register']").exists())
			.andExpect(jsonPath("$.paths['/api/v1/auth/login']").exists())
			.andExpect(jsonPath("$.components.schemas.RegisterRequest.properties.length()").value(3));
	}

	private ResultActions register(String email, String role) throws Exception {
		return send("/api/v1/auth/register",
				"{\"email\":\"%s\",\"password\":\"parola-1234\",\"role\":\"%s\"}".formatted(email, role));
	}

	private ResultActions login(String email, String password) throws Exception {
		return send("/api/v1/auth/login", "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password));
	}

	private ResultActions send(String path, String json) throws Exception {
		return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private static String body(ResultActions result) throws Exception {
		return result.andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
	}

}
