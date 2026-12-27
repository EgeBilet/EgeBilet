package com.egebilet.identity.user;

import java.util.Locale;
import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/** Kullanıcılara tek giriş noktası: e-posta küçük harfe burada çevrilir, parola burada hash'lenir. */
@Service
public class UserService {

	private final UserRepository users;

	private final PasswordEncoder passwordEncoder;

	UserService(UserRepository users, PasswordEncoder passwordEncoder) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
	}

	/** E-posta kayıtlıysa DataIntegrityViolationException fırlatır. */
	public User create(String email, String rawPassword, Role role) {
		return users.saveAndFlush(new User(normalize(email), passwordEncoder.encode(rawPassword), role));
	}

	public Optional<User> findByEmail(String email) {
		return users.findByEmail(normalize(email));
	}

	// Locale.ROOT: Türkçe yerelde "I" harfi "ı" olur ve e-posta eşleşmez.
	private static String normalize(String email) {
		return email.toLowerCase(Locale.ROOT);
	}

}
