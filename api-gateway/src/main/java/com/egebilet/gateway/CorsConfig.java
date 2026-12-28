package com.egebilet.gateway;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/** Tarayıcıdan yalnızca web portal çağırabilir. {@link SecurityConfig} token kontrolünden önce uygular. */
@Configuration
class CorsConfig {

	@Bean
	CorsConfigurationSource corsConfigurationSource(@Value("${gateway.allowed-origin}") String allowedOrigin) {
		var cors = new CorsConfiguration();
		cors.setAllowedOrigins(List.of(allowedOrigin));
		cors.setAllowedMethods(List.of("GET", "POST"));
		cors.setAllowedHeaders(List.of(CorsConfiguration.ALL));
		var source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/api/**", cors);
		return source;
	}

}
