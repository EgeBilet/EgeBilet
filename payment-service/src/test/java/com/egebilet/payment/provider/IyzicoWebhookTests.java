package com.egebilet.payment.provider;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import com.egebilet.payment.TestcontainersConfiguration;
import com.egebilet.payment.payment.CreatePayment;
import com.egebilet.payment.payment.PaymentService;
import com.egebilet.payment.payment.PaymentStatus;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** iyzico yerine yerel bir sunucu cevap verir; internet ve anahtar gerekmez. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = { "payment.iyzico.api-key=api", "payment.iyzico.secret-key=gizli",
		"payment.iyzico.signature-required=true" })
@AutoConfigureMockMvc
@ActiveProfiles("iyzico")
class IyzicoWebhookTests {

	private static final HttpServer IYZICO = startServer();

	private static volatile String token;

	private static volatile String detail;

	private final UUID orderId = UUID.randomUUID();

	@Autowired
	PaymentService service;

	@Autowired
	JdbcClient jdbc;

	@Autowired
	MockMvc mvc;

	@DynamicPropertySource
	static void iyzico(DynamicPropertyRegistry registry) {
		registry.add("payment.iyzico.base-url", () -> "http://localhost:" + IYZICO.getAddress().getPort());
	}

	@AfterAll
	static void stopServer() {
		IYZICO.stop(0);
	}

	@BeforeEach
	void createPayment() {
		token = UUID.randomUUID().toString();
		detail = """
				{"status":"success","paymentStatus":"SUCCESS","fraudStatus":1,"paymentId":"42"}""";
		service.create(UUID.randomUUID(),
				new CreatePayment(orderId, UUID.randomUUID(), 15050, "TRY", Instant.now().plusSeconds(600)));
	}

	@Test
	void gecerliBildirimOdemeyiBirKezSonuclandirir() throws Exception {
		webhook(token, sign(token)).andExpect(status().isOk());
		webhook(token, sign(token)).andExpect(status().isOk());

		assertThat(paymentStatus()).isEqualTo(PaymentStatus.SUCCEEDED);
		assertThat(service.findByOrderId(orderId).orElseThrow().getProviderPaymentId()).isEqualTo("42");
		assertThat(jdbc.sql("select count(*) from outbox where message_key = ?")
			.param(orderId.toString())
			.query(Integer.class)
			.single()).isEqualTo(1);
	}

	@Test
	void gecersizVeyaEksikImzaReddedilir() throws Exception {
		webhook(token, sign("baska")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").exists());
		mvc.perform(post("/api/v1/payments/webhook").content(body(token))).andExpect(status().isBadRequest());
		mvc.perform(post("/api/v1/payments/webhook").content("{bozuk")).andExpect(status().isBadRequest());

		assertThat(paymentStatus()).isEqualTo(PaymentStatus.PENDING);
	}

	@Test
	void iyzicoOdemeyiDogrulamazsaDurumDegismez() throws Exception {
		detail = """
				{"status":"success","paymentStatus":"FAILURE","fraudStatus":1}""";

		webhook(token, sign(token)).andExpect(status().isOk());

		assertThat(paymentStatus()).isEqualTo(PaymentStatus.PENDING);
	}

	@Test
	void sonucOgrenilemezse200Donulmez() throws Exception {
		detail = "";

		webhook(token, sign(token)).andExpect(status().is5xxServerError());
	}

	@Test
	void bilinmeyenOturumAtlanir() throws Exception {
		webhook("yok", sign("yok")).andExpect(status().isOk());
	}

	private PaymentStatus paymentStatus() {
		return service.findByOrderId(orderId).orElseThrow().getStatus();
	}

	private ResultActions webhook(String token, String signature) throws Exception {
		return mvc.perform(
				post("/api/v1/payments/webhook").header("X-IYZ-SIGNATURE-V3", signature).content(body(token)));
	}

	private static String body(String token) {
		return """
				{"paymentConversationId":"c-1","merchantId":1,"token":"%s","status":"SUCCESS",
				"iyziReferenceCode":"r-1","iyziEventType":"CHECKOUT_FORM_AUTH","iyziEventTime":1,"iyziPaymentId":42}"""
			.formatted(token);
	}

	private static String sign(String token) throws Exception {
		Mac mac = Mac.getInstance("HmacSHA256");
		mac.init(new SecretKeySpec("gizli".getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
		String signed = "gizli" + "CHECKOUT_FORM_AUTH" + "42" + token + "c-1" + "SUCCESS";
		return HexFormat.of().formatHex(mac.doFinal(signed.getBytes(StandardCharsets.UTF_8)));
	}

	private static HttpServer startServer() {
		try {
			HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
			server.createContext("/", exchange -> {
				String response = exchange.getRequestURI().getPath().endsWith("/detail") ? detail
						: """
								{"status":"success","token":"%s","paymentPageUrl":"http://iyzico/%s"}""".formatted(token,
								token);
				byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
				exchange.getResponseHeaders().add("Content-Type", "application/json");
				exchange.sendResponseHeaders(200, bytes.length == 0 ? -1 : bytes.length);
				exchange.getResponseBody().write(bytes);
				exchange.close();
			});
			server.start();
			return server;
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}

}
