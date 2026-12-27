package com.egebilet.ornek;

import java.io.IOException;
import java.util.UUID;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

/** Servisine kopyala, paket adını ve "Servisin uçları" bölümünü değiştir. Anlatım: docs/guvenlik-ayari.md */
@Configuration
class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		AuthenticationEntryPoint unauthorized = (request, response, ex) -> writeError(response, 401, "UNAUTHORIZED",
				"Oturum geçersiz veya süresi dolmuş.");
		AccessDeniedHandler forbidden = (request, response, ex) -> writeError(response, 403, "FORBIDDEN",
				"Bu işlem için yetkiniz yok.");
		return http
			// Çerez ve oturum yok; token Authorization başlığıyla geldiği için CSRF koruması gerekmez.
			.csrf(AbstractHttpConfigurer::disable)
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.authorizeHttpRequests(requests -> requests
				.requestMatchers("/actuator/health", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
				.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
				// --- Servisin uçları: başla ---
				.requestMatchers(HttpMethod.GET, "/api/v1/events", "/api/v1/events/*").permitAll()
				.requestMatchers(HttpMethod.POST, "/api/v1/events").hasRole("ORGANIZER")
				// --- Servisin uçları: bitir ---
				.anyRequest().authenticated())
			.oauth2ResourceServer(server -> server
				.jwt(jwt -> jwt.jwtAuthenticationConverter(roleConverter()))
				.authenticationEntryPoint(unauthorized)
				.accessDeniedHandler(forbidden))
			.exceptionHandling(errors -> errors.authenticationEntryPoint(unauthorized).accessDeniedHandler(forbidden))
			.build();
	}

	/** Token'daki "role": "ORGANIZER" değeri hasRole("ORGANIZER") ile eşleşsin. */
	private static JwtAuthenticationConverter roleConverter() {
		var authorities = new JwtGrantedAuthoritiesConverter();
		authorities.setAuthoritiesClaimName("role");
		authorities.setAuthorityPrefix("ROLE_");
		var converter = new JwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(authorities);
		return converter;
	}

	private static void writeError(HttpServletResponse response, int status, String code, String message)
			throws IOException {
		response.setStatus(status);
		response.setContentType("application/json;charset=UTF-8");
		response.getWriter()
			.write("{\"code\":\"%s\",\"message\":\"%s\",\"correlationId\":\"%s\"}".formatted(code, message,
					UUID.randomUUID()));
	}

}
