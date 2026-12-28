package com.egebilet.identity.user;

import java.util.Locale;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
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

	public User create(String email, String rawPassword, Role role) {
		try {
			return users.saveAndFlush(new User(normalize(email), passwordEncoder.encode(rawPassword), role));
		}
		catch (DataIntegrityViolationException ex) {
			// Önceden sorgulamak yetmez: aynı anda gelen iki kayıttan birini ancak UNIQUE kısıtı durdurur.
			// Diğer alanlar istekte doğrulandığı için buraya yalnızca e-posta çakışması düşer.
			throw new EmailTakenException();
		}
	}

	public Optional<User> findByEmail(String email) {
		return users.findByEmail(normalize(email));
	}

	/** E-posta yoksa da parola yanlışsa da boş döner; çağıran ikisini ayırt edemez. */
	public Optional<User> authenticate(String email, String rawPassword) {
		return findByEmail(email).filter(user -> passwordEncoder.matches(rawPassword, user.getPasswordHash()));
	}

	// Locale.ROOT: Türkçe yerelde "I" harfi "ı" olur ve e-posta eşleşmez.
	private static String normalize(String email) {
		return email.toLowerCase(Locale.ROOT);
	}

}
