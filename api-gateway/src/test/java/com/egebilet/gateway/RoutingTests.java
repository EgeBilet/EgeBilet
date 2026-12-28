package com.egebilet.gateway;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;

/** Gerçek servisler yerine, aldığı isteği geri yazan sahte servisler kullanılır. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
class RoutingTests {

	private static final String WEB_PORTAL = "http://localhost:3000";

	@Autowired
	private RestTestClient client;

	@DynamicPropertySource
	static void fakeServices(DynamicPropertyRegistry registry) throws IOException {
		for (String service : new String[] { "identity", "event", "ticket", "order", "payment" }) {
			String url = startFakeService(service);
			registry.add(service.toUpperCase(Locale.ROOT) + "_SERVICE_URL", () -> url);
		}
	}

	@ParameterizedTest
	@CsvSource({
			"POST, /api/v1/auth/register, identity",
			"POST, /api/v1/auth/login, identity",
			"GET, /api/v1/events, event",
			"GET, /api/v1/events/42, event",
			"POST, /api/v1/events, event",
			"GET, /api/v1/events/42/ticket-types, ticket",
			"POST, /api/v1/events/42/ticket-types, ticket",
			"GET, /api/v1/tickets/me, ticket",
			"POST, /api/v1/orders, order",
			"GET, /api/v1/orders/42, order",
			"GET, /api/v1/payments/42/session, payment",
			"POST, /api/v1/payments/webhook, payment" })
	void routesToOwningServiceWithoutChangingPath(String method, String path, String service) {
		client.method(HttpMethod.valueOf(method))
			.uri(path)
			.exchange()
			.expectStatus()
			.isOk()
			.expectBody(String.class)
			.isEqualTo("%s|%s %s|null|".formatted(service, method, path));
	}

	@Test
	void forwardsTokenAndBody() {
		client.post()
			.uri("/api/v1/events")
			.header("Authorization", "Bearer abc")
			.contentType(MediaType.APPLICATION_JSON)
			.body("{\"title\":\"Caz\"}")
			.exchange()
			.expectStatus()
			.isOk()
			.expectBody(String.class)
			.isEqualTo("event|POST /api/v1/events|Bearer abc|{\"title\":\"Caz\"}");
	}

	@Test
	void unknownPathReturnsCommonErrorBody() {
		client.get()
			.uri("/api/v1/yok")
			.exchange()
			.expectStatus()
			.isNotFound()
			.expectBody()
			.jsonPath("$.code")
			.isEqualTo("NOT_FOUND")
			.jsonPath("$.correlationId")
			.exists();
	}

	@Test
	void webPortalPassesCorsPreflight() {
		preflight(WEB_PORTAL).expectStatus()
			.isOk()
			.expectHeader()
			.valueEquals("Access-Control-Allow-Origin", WEB_PORTAL);
	}

	@Test
	void otherOriginsAreRejected() {
		preflight("http://kotu.example").expectStatus().isForbidden();
	}

	private RestTestClient.ResponseSpec preflight(String origin) {
		return client.options()
			.uri("/api/v1/events")
			.header("Origin", origin)
			.header("Access-Control-Request-Method", "POST")
			.header("Access-Control-Request-Headers", "authorization,content-type")
			.exchange();
	}

	/** Yanıt: {@code servis|yöntem yol|Authorization|gövde}. */
	private static String startFakeService(String name) throws IOException {
		HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
		server.createContext("/", exchange -> {
			String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
			byte[] response = "%s|%s %s|%s|%s"
				.formatted(name, exchange.getRequestMethod(), exchange.getRequestURI(),
						exchange.getRequestHeaders().getFirst("Authorization"), body)
				.getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().set("Content-Type", "text/plain;charset=UTF-8");
			exchange.sendResponseHeaders(200, response.length);
			exchange.getResponseBody().write(response);
			exchange.close();
		});
		server.start();
		return "http://localhost:" + server.getAddress().getPort();
	}

}
