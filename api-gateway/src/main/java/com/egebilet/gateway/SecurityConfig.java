package com.egebilet.gateway;

import java.io.IOException;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;

/** Yalnızca token'ı doğrular; rol ve sahiplik kontrolü servislerin işidir. */
@Configuration
class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		AuthenticationEntryPoint unauthorized = (request, response, ex) -> writeUnauthorized(response);
		return http
			.cors(Customizer.withDefaults())
			// Çerez ve oturum yok; token Authorization başlığıyla geldiği için CSRF koruması gerekmez.
			.csrf(AbstractHttpConfigurer::disable)
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.authorizeHttpRequests(requests -> requests
				.requestMatchers("/actuator/health").permitAll()
				.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
				// Açık uçlar yöntemiyle yazılır; yoksa POST /api/v1/events de açılırdı.
				.requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login",
						"/api/v1/payments/webhook")
				.permitAll()
				.requestMatchers(HttpMethod.GET, "/api/v1/events", "/api/v1/events/*",
						"/api/v1/events/*/ticket-types")
				.permitAll()
				.anyRequest().authenticated())
			.oauth2ResourceServer(server -> server.jwt(Customizer.withDefaults())
				.authenticationEntryPoint(unauthorized))
			.exceptionHandling(errors -> errors.authenticationEntryPoint(unauthorized))
			.build();
	}

	private static void writeUnauthorized(HttpServletResponse response) throws IOException {
		ApiError error = ApiError.of("UNAUTHORIZED", "Oturum geçersiz veya süresi dolmuş.");
		response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
		response.setContentType("application/json;charset=UTF-8");
		response.getWriter()
			.write("{\"code\":\"%s\",\"message\":\"%s\",\"correlationId\":\"%s\"}".formatted(error.code(),
					error.message(), error.correlationId()));
	}

}
