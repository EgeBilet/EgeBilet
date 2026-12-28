package com.egebilet.identity.user;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Yalnızca "local" profilinde açılan deneme hesapları; web-portal'ın örnek hesaplarıyla aynıdır. */
@Component
@Profile("local")
class DemoUsers implements ApplicationRunner {

	static final String PASSWORD = "mock-parola";

	private final UserService users;

	DemoUsers(UserService users) {
		this.users = users;
	}

	@Override
	public void run(ApplicationArguments args) {
		createIfMissing("user@egebilet.test", Role.USER);
		createIfMissing("organizator@egebilet.test", Role.ORGANIZER);
	}

	private void createIfMissing(String email, Role role) {
		if (users.findByEmail(email).isEmpty()) {
			users.create(email, PASSWORD, role);
		}
	}

}
