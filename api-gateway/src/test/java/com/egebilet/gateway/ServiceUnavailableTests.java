package com.egebilet.gateway;

import java.io.IOException;
import java.net.ServerSocket;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = "spring.http.clients.read-timeout=300ms")
@AutoConfigureRestTestClient
class ServiceUnavailableTests {

	@Autowired
	private RestTestClient client;

	@DynamicPropertySource
	static void services(DynamicPropertyRegistry registry) throws IOException {
		int closedPort;
		try (ServerSocket socket = new ServerSocket(0)) {
			closedPort = socket.getLocalPort();
		}
		// Bağlantıyı kabul eder ama hiç yanıt vermez.
		ServerSocket silentService = new ServerSocket(0);
		String identity = FakeServices.start("identity");
		registry.add("IDENTITY_SERVICE_URL", () -> identity);
		registry.add("EVENT_SERVICE_URL", () -> "http://localhost:" + closedPort);
		registry.add("ORDER_SERVICE_URL", () -> "http://localhost:" + silentService.getLocalPort());
	}

	@Test
	void closedServiceReturns503() {
		expectServiceUnavailable("/api/v1/events");
	}

	@Test
	void silentServiceReturns503AfterTimeout() {
		expectServiceUnavailable("/api/v1/orders/42");
	}

	private void expectServiceUnavailable(String path) {
		client.get()
			.uri(path)
			.header("Authorization", "Bearer " + FakeServices.validToken())
			.exchange()
			.expectStatus()
			.isEqualTo(503)
			.expectBody()
			.jsonPath("$.code")
			.isEqualTo("SERVICE_UNAVAILABLE")
			.jsonPath("$.message")
			.exists()
			.jsonPath("$.correlationId")
			.exists();
	}

}
