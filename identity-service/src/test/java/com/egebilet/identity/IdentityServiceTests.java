package com.egebilet.identity;

import java.util.Locale;

import com.egebilet.identity.user.EmailTakenException;
import com.egebilet.identity.user.Role;
import com.egebilet.identity.user.User;
import com.egebilet.identity.user.UserService;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class IdentityServiceTests {

	@Autowired
	UserService users;

	@Autowired
	PasswordEncoder passwordEncoder;

	@Autowired
	MockMvc mvc;

	@Test
	void parolaHashlenerekSaklanir() {
		users.create("hash@egebilet.test", "cok-gizli-parola", Role.ORGANIZER);

		User saved = users.findByEmail("hash@egebilet.test").orElseThrow();
		assertThat(saved.getPasswordHash()).doesNotContain("cok-gizli-parola");
		assertThat(passwordEncoder.matches("cok-gizli-parola", saved.getPasswordHash())).isTrue();
		assertThat(saved.getRole()).isEqualTo(Role.ORGANIZER);
	}

	@Test
	void epostaBuyukKucukHarfFarkiylaIkinciKezKaydedilemez() {
		users.create("ayni@egebilet.test", "parola-1234", Role.USER);

		assertThatThrownBy(() -> users.create("AYNI@EgeBilet.test", "parola-1234", Role.USER))
			.isInstanceOf(EmailTakenException.class);
	}

	@Test
	void demoHesaplariYerelProfilDisindaAcilmaz() {
		assertThat(users.findByEmail("user@egebilet.test")).isEmpty();
	}

	@Test
	void turkceYereldeBuyukIHarfiDogruCevrilir() {
		Locale previous = Locale.getDefault();
		Locale.setDefault(Locale.of("tr", "TR"));
		try {
			users.create("IZMIR@EGEBILET.TEST", "parola-1234", Role.USER);
			assertThat(users.findByEmail("izmir@egebilet.test")).isPresent();
		}
		finally {
			Locale.setDefault(previous);
		}
	}

	@Test
	void saglikUcuAcikDigerleriKapali() throws Exception {
		mvc.perform(get("/actuator/health")).andExpect(status().isOk());
		mvc.perform(get("/api/v1/users")).andExpect(status().isForbidden());
	}

}
