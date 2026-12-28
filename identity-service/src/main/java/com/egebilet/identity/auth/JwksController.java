package com.egebilet.identity.auth;

import java.util.Map;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class JwksController {

	private final Map<String, Object> jwks;

	JwksController(RSAKey signingKey) {
		this.jwks = new JWKSet(signingKey.toPublicJWK()).toJSONObject();
	}

	@GetMapping("/.well-known/jwks.json")
	Map<String, Object> jwks() {
		return jwks;
	}

}
