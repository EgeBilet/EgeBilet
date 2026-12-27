package com.egebilet.payment.provider;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

/** Sahte ödeme sayfasını yalnızca "fake" profilinde açar. */
@Configuration
@Profile("fake")
class FakeProviderSecurityConfig {

	@Bean
	@Order(1)
	SecurityFilterChain fakeProviderFilterChain(HttpSecurity http) throws Exception {
		return http
			.securityMatcher("/fake-provider/**")
			.csrf(AbstractHttpConfigurer::disable)
			.authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
			.build();
	}

}
