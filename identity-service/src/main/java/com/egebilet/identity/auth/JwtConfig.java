package com.egebilet.identity.auth;

import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

@Configuration
class JwtConfig {

	private static final Logger log = LoggerFactory.getLogger(JwtConfig.class);

	/** Anahtar verilmezse her açılışta yenisi üretilir; yerelde yeterli, ama yeniden başlatma eski token'ları geçersiz kılar. */
	@Bean
	RSAKey signingKey(@Value("${identity.jwt.private-key}") String privateKey)
			throws JOSEException, GeneralSecurityException {
		if (privateKey.isBlank()) {
			log.warn("IDENTITY_JWT_PRIVATE_KEY yok, geçici anahtar üretildi. Yeniden başlatınca eski token'lar geçersiz olur.");
			return new RSAKeyGenerator(2048).keyIDFromThumbprint(true).generate();
		}
		return parse(privateKey);
	}

	@Bean
	JwtEncoder jwtEncoder(RSAKey signingKey) {
		return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(signingKey)));
	}

	/** Base64 PKCS#8 DER. kid anahtardan türetilir, yani aynı anahtar her açılışta aynı kid'i verir. */
	static RSAKey parse(String base64) throws GeneralSecurityException, JOSEException {
		KeyFactory rsa = KeyFactory.getInstance("RSA");
		var privateKey = (RSAPrivateCrtKey) rsa
			.generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(base64.strip())));
		var publicKey = (RSAPublicKey) rsa
			.generatePublic(new RSAPublicKeySpec(privateKey.getModulus(), privateKey.getPublicExponent()));
		return new RSAKey.Builder(publicKey).privateKey(privateKey).keyIDFromThumbprint().build();
	}

}
