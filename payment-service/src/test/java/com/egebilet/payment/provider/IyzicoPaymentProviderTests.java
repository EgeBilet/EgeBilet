package com.egebilet.payment.provider;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import com.egebilet.payment.payment.Payment;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** iyzico yerine yerel bir sunucu cevap verir; internet ve anahtar gerekmez. */
class IyzicoPaymentProviderTests {

	private final Payment payment = new Payment(UUID.randomUUID(), UUID.randomUUID(), 15050, "TRY",
			Instant.now().plusSeconds(600));

	private HttpServer server;

	private String response;

	private String body;

	private String authorization;

	private String randomKey;

	private String path;

	private String acceptEncoding;

	@BeforeEach
	void start() throws Exception {
		server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
		server.createContext("/", exchange -> {
			body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
			authorization = exchange.getRequestHeaders().getFirst("Authorization");
			randomKey = exchange.getRequestHeaders().getFirst("x-iyzi-rnd");
			acceptEncoding = exchange.getRequestHeaders().getFirst("Accept-Encoding");
			path = exchange.getRequestURI().getPath();
			byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().add("Content-Type", "application/json");
			exchange.sendResponseHeaders(200, bytes.length);
			exchange.getResponseBody().write(bytes);
			exchange.close();
		});
		server.start();
	}

	@AfterEach
	void stop() {
		server.stop(0);
	}

	@Test
	void oturumAcar() throws Exception {
		response = """
				{"status":"success","token":"abc","paymentPageUrl":"https://sandbox-cpp.iyzipay.com?token=abc"}""";

		ProviderSession session = provider().openSession(payment);

		assertThat(session.reference()).isEqualTo("abc");
		assertThat(session.paymentUrl()).isEqualTo("https://sandbox-cpp.iyzipay.com?token=abc");
		assertThat(acceptEncoding).isNull();
		JsonNode request = JsonMapper.shared().readTree(body);
		assertThat(request.path("price").asString()).isEqualTo("150.50");
		assertThat(request.path("conversationId").asString()).isEqualTo(payment.getOrderId().toString());
		assertThat(request.path("callbackUrl").asString()).isEqualTo("http://web/orders/" + payment.getOrderId());

		Mac mac = Mac.getInstance("HmacSHA256");
		mac.init(new SecretKeySpec("gizli".getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
		String signature = HexFormat.of()
			.formatHex(mac.doFinal((randomKey + path + body).getBytes(StandardCharsets.UTF_8)));
		assertThat(new String(Base64.getDecoder().decode(authorization.substring("IYZWSv2 ".length()))))
			.isEqualTo("apiKey:api&randomKey:" + randomKey + "&signature:" + signature);
	}

	@Test
	void reddedilenIstekHataVerir() {
		response = """
				{"status":"failure","errorCode":"5","errorMessage":"email hatalı"}""";

		assertThatThrownBy(() -> provider().openSession(payment)).isInstanceOf(ProviderException.class)
			.hasMessageContaining("email hatalı");
	}

	@Test
	void bosCevapHataVerir() {
		response = "";

		assertThatThrownBy(() -> provider().openSession(payment)).isInstanceOf(ProviderException.class)
			.hasMessageContaining("boş cevap");
	}

	private IyzicoPaymentProvider provider() {
		return new IyzicoPaymentProvider("http://localhost:" + server.getAddress().getPort(), "api", "gizli",
				"http://web/orders/", true);
	}

}
