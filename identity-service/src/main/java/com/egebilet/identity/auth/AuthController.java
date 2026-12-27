package com.egebilet.identity.auth;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import com.egebilet.identity.user.Role;
import com.egebilet.identity.user.User;
import com.egebilet.identity.user.UserService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
class AuthController {

	private final UserService users;

	private final TokenService tokens;

	AuthController(UserService users, TokenService tokens) {
		this.users = users;
		this.tokens = tokens;
	}

	@PostMapping("/register")
	@ResponseStatus(HttpStatus.CREATED)
	RegisterResponse register(@Valid @RequestBody RegisterRequest request) {
		return new RegisterResponse(users.create(request.email(), request.password(), request.role()).getId());
	}

	@PostMapping("/login")
	LoginResponse login(@Valid @RequestBody LoginRequest request) {
		User user = users.authenticate(request.email(), request.password()).orElseThrow(BadCredentialsException::new);
		return new LoginResponse(tokens.issue(user), TokenService.TTL.toSeconds());
	}

	record RegisterRequest(
			@NotBlank(message = "E-posta zorunlu.") @Email(message = "E-posta geçersiz.") @Size(max = 254,
					message = "E-posta çok uzun.") String email,
			@NotNull(message = "Parola zorunlu.") @Size(min = 8,
					message = "Parola en az 8 karakter olmalı.") String password,
			@NotNull(message = "Rol USER veya ORGANIZER olmalı.") Role role) {

		// BCrypt 72 bayttan sonrasını işleyemez; sınır karakter değil bayttır.
		@Hidden
		@AssertTrue(message = "Parola çok uzun.")
		boolean isPasswordWithinBcryptLimit() {
			return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
		}

		// Parola loglara düşmesin.
		@Override
		public String toString() {
			return "RegisterRequest[email=" + email + ", role=" + role + "]";
		}

	}

	record RegisterResponse(UUID userId) {
	}

	record LoginRequest(@NotBlank(message = "E-posta zorunlu.") String email,
			@NotBlank(message = "Parola zorunlu.") String password) {

		@Override
		public String toString() {
			return "LoginRequest[email=" + email + "]";
		}

	}

	record LoginResponse(String accessToken, long expiresIn) {
	}

}
