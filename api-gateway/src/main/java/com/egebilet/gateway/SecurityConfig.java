package com.egebilet.gateway;

import java.io.IOException;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.ObjectPostProcessor;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;

/** Yalnızca token'ı doğrular; rol ve sahiplik kontrolü servislerin işidir. */
@Configuration
class SecurityConfig {

	private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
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
				.authenticationEntryPoint(SecurityConfig::writeError)
				.withObjectPostProcessor(reportServiceErrors()))
			.exceptionHandling(errors -> errors.authenticationEntryPoint(SecurityConfig::writeError))
			.build();
	}

	/** Açık anahtar alınamazsa Spring hatayı fırlatır ve 500 döner; bunun yerine ortak hata gövdesi yazılır. */
	private static ObjectPostProcessor<BearerTokenAuthenticationFilter> reportServiceErrors() {
		return new ObjectPostProcessor<>() {
			@Override
			public <O extends BearerTokenAuthenticationFilter> O postProcess(O filter) {
				filter.setAuthenticationFailureHandler(SecurityConfig::writeError);
				return filter;
			}
		};
	}

	private static void writeError(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException ex) throws IOException {
		// Token yanlış değil, identity-service'e ulaşılamadığı için doğrulanamadı.
		boolean serviceError = ex instanceof AuthenticationServiceException;
		ApiError error = serviceError ? ApiError.serviceUnavailable()
				: ApiError.of("UNAUTHORIZED", "Oturum geçersiz veya süresi dolmuş.");
		if (serviceError) {
			log.warn("Token doğrulanamadı, correlationId={}: {}", error.correlationId(), ex.getMessage());
		}
		response.setStatus(serviceError ? HttpServletResponse.SC_SERVICE_UNAVAILABLE
				: HttpServletResponse.SC_UNAUTHORIZED);
		response.setContentType("application/json;charset=UTF-8");
		response.getWriter()
			.write("{\"code\":\"%s\",\"message\":\"%s\",\"correlationId\":\"%s\"}".formatted(error.code(),
					error.message(), error.correlationId()));
	}

}
