package com.egebilet.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.test.web.servlet.client.RestTestClient;

/** Gateway açık anahtarı hiç alamadan identity-service kapanmış. 1 numaralı portta kimse dinlemez. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = "IDENTITY_SERVICE_URL=http://localhost:1")
@AutoConfigureRestTestClient
class IdentityUnavailableTests {

	@Autowired
	private RestTestClient client;

	@Test
	void requestWithTokenReturns503() {
		client.get()
			.uri("/api/v1/tickets/me")
			.header("Authorization", "Bearer " + FakeServices.validToken())
			.exchange()
			.expectStatus()
			.isEqualTo(503)
			.expectBody()
			.jsonPath("$.code")
			.isEqualTo("SERVICE_UNAVAILABLE")
			.jsonPath("$.correlationId")
			.exists();
	}

	@Test
	void requestWithoutTokenStillReturns401() {
		client.get().uri("/api/v1/tickets/me").exchange().expectStatus().isUnauthorized();
	}

}
