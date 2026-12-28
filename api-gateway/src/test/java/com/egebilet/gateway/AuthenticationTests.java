package com.egebilet.gateway;

import java.io.IOException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
class AuthenticationTests {

	@Autowired
	private RestTestClient client;

	@DynamicPropertySource
	static void fakeServices(DynamicPropertyRegistry registry) throws IOException {
		String url = FakeServices.start("fake");
		for (String service : new String[] { "IDENTITY", "EVENT", "TICKET", "ORDER", "PAYMENT" }) {
			registry.add(service + "_SERVICE_URL", () -> url);
		}
	}

	@ParameterizedTest
	@CsvSource({
			"POST, /api/v1/auth/register",
			"POST, /api/v1/auth/login",
			"GET, /api/v1/events",
			"GET, /api/v1/events/42",
			"GET, /api/v1/events/42/ticket-types",
			"POST, /api/v1/payments/webhook",
			"GET, /actuator/health" })
	void openEndpointsWorkWithoutToken(String method, String path) {
		client.method(HttpMethod.valueOf(method)).uri(path).exchange().expectStatus().isOk();
	}

	@ParameterizedTest
	@CsvSource({
			"POST, /api/v1/events",
			"POST, /api/v1/events/42/ticket-types",
			"GET, /api/v1/tickets/me",
			"POST, /api/v1/orders",
			"GET, /api/v1/orders/42",
			"GET, /api/v1/payments/42/session" })
	void protectedEndpointsRequireToken(String method, String path) {
		expectUnauthorized(client.method(HttpMethod.valueOf(method)).uri(path).exchange());
	}

	@Test
	void validTokenIsAccepted() {
		callWithToken(FakeServices.validToken()).expectStatus().isOk();
	}

	@Test
	void malformedTokenIsRejected() {
		expectUnauthorized(callWithToken("bozuk.token.degeri"));
	}

	@Test
	void expiredTokenIsRejected() {
		expectUnauthorized(callWithToken(FakeServices.expiredToken()));
	}

	@Test
	void tokenSignedWithAnotherKeyIsRejected() {
		expectUnauthorized(callWithToken(FakeServices.tokenSignedWithAnotherKey()));
	}

	/** CORS başlığı olmazsa tarayıcı 401 yanıtını web portala göstermez. */
	@Test
	void unauthorizedResponseIsReadableByWebPortal() {
		client.get()
			.uri("/api/v1/tickets/me")
			.header("Origin", "http://localhost:3000")
			.exchange()
			.expectStatus()
			.isUnauthorized()
			.expectHeader()
			.valueEquals("Access-Control-Allow-Origin", "http://localhost:3000");
	}

	private RestTestClient.ResponseSpec callWithToken(String token) {
		return client.get().uri("/api/v1/tickets/me").header("Authorization", "Bearer " + token).exchange();
	}

	private static void expectUnauthorized(RestTestClient.ResponseSpec response) {
		response.expectStatus()
			.isUnauthorized()
			.expectBody()
			.jsonPath("$.code")
			.isEqualTo("UNAUTHORIZED")
			.jsonPath("$.correlationId")
			.exists();
	}

}
