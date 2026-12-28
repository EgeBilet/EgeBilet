package com.egebilet.identity.user;

import com.egebilet.identity.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@ActiveProfiles("local")
class DemoUsersTests {

	@Autowired
	UserService users;

	@Autowired
	DemoUsers demoUsers;

	@Test
	void hesaplarBirKezAcilirVeGirisYapabilir() {
		demoUsers.run(null); // ikinci açılış

		assertThat(users.authenticate("user@egebilet.test", DemoUsers.PASSWORD)).get()
			.extracting(User::getRole)
			.isEqualTo(Role.USER);
		assertThat(users.authenticate("organizator@egebilet.test", DemoUsers.PASSWORD)).get()
			.extracting(User::getRole)
			.isEqualTo(Role.ORGANIZER);
	}

}
