package com.egebilet.payment;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import com.egebilet.payment.payment.Payment;
import com.egebilet.payment.payment.PaymentRepository;
import com.egebilet.payment.payment.PaymentStatus;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Komutlar gerçek Kafka üzerinden gönderilir. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("fake")
class PaymentSessionTests {

	private final UUID orderId = UUID.randomUUID();

	private final UUID userId = UUID.randomUUID();

	@Autowired
	KafkaTemplate<String, String> kafka;

	@Autowired
	ConsumerFactory<String, String> consumers;

	@Autowired
	PaymentRepository payments;

	@Autowired
	JdbcClient jdbc;

	@Autowired
	MockMvc mvc;

	@Test
	void odemeAdresiYalnizcaSiparisSahibineVerilir() throws Exception {
		createPayment(Instant.now().plusSeconds(600));
		waitUntil(this::sessionReady);

		session(userId).andExpect(status().isOk())
			.andExpect(jsonPath("$.paymentUrl", startsWith("http://localhost:8085/fake-provider/")));
		session(UUID.randomUUID()).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
		mvc.perform(get("/api/v1/payments/{id}/session", orderId)).andExpect(status().isUnauthorized());
	}

	@Test
	void odemeYoksa404Doner() throws Exception {
		session(userId).andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value("SESSION_NOT_FOUND"))
			.andExpect(jsonPath("$.correlationId").exists());
	}

	@Test
	void iptalEdilenOdemeninAdresiVerilmez() throws Exception {
		createPayment(Instant.now().plusSeconds(600));
		send("CancelPayment", "{\"orderId\":\"%s\"}".formatted(orderId));
		waitUntil(() -> payments.findByOrderId(orderId)
			.filter(payment -> payment.getStatus() == PaymentStatus.CANCELLED)
			.isPresent());

		session(userId).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("SESSION_NOT_FOUND"));
	}

	@Test
	void alinmisOdemeIptalEdilmez() {
		createPayment(Instant.now().plusSeconds(600));
		waitUntil(this::sessionReady);
		payments.markSucceeded(payment().getId(), "p-1");

		send("CancelPayment", "{\"orderId\":\"%s\"}".formatted(orderId));
		waitForEarlierMessages();

		assertThat(payment().getStatus()).isEqualTo(PaymentStatus.SUCCEEDED);
	}

	@Test
	void suresiGecmisKomutIcinOturumAcilmaz() {
		createPayment(Instant.now().minusSeconds(1));
		waitForEarlierMessages();

		assertThat(payments.findByOrderId(orderId)).isEmpty();
	}

	@Test
	void tekrarGelenKomutIkinciOturumAcmaz() {
		createPayment(Instant.now().plusSeconds(600));
		waitUntil(this::sessionReady);
		String reference = payment().getProviderReference();

		createPayment(Instant.now().plusSeconds(600));
		waitForEarlierMessages();

		assertThat(payment().getProviderReference()).isEqualTo(reference);
	}

	@Test
	void bozukMesajDeadLetteraYazilir() {
		try (Consumer<String, String> consumer = consumers.createConsumer("dlt-" + orderId, "")) {
			consumer.subscribe(List.of("payment.commands.dlt"));
			kafka.send("payment.commands", orderId.toString(), "{bozuk").join();

			waitUntil(() -> {
				for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofMillis(200))) {
					if (orderId.toString().equals(record.key())) {
						return record.value().equals("{bozuk");
					}
				}
				return false;
			});
		}
	}

	@Test
	void ucretsizSiparisOdemeSayfasiAcilmadanTamamlanir() throws Exception {
		createPayment(0, Instant.now().plusSeconds(600));
		createPayment(0, Instant.now().plusSeconds(600));
		waitForEarlierMessages();

		assertThat(payment().getStatus()).isEqualTo(PaymentStatus.SUCCEEDED);
		assertThat(payment().getProviderReference()).isNull();
		assertThat(jdbc.sql("select count(*) from outbox where message_key = ? and payload like '%PaymentSucceeded%'")
			.param(orderId.toString())
			.query(Integer.class)
			.single()).isEqualTo(1);
		session(userId).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("SESSION_NOT_FOUND"));
	}

	@Test
	void eksiTutarKabulEdilmez() {
		createPayment(-1, Instant.now().plusSeconds(600));
		waitForEarlierMessages();

		assertThat(payments.findByOrderId(orderId)).isEmpty();
	}

	private void createPayment(Instant expiresAt) {
		createPayment(15050, expiresAt);
	}

	private void createPayment(long amount, Instant expiresAt) {
		send("CreatePayment", """
				{"orderId":"%s","userId":"%s","amount":%d,"currency":"TRY","expiresAt":"%s","yeniAlan":1}"""
			.formatted(orderId, userId, amount, expiresAt));
	}

	private void send(String type, String payload) {
		send(orderId, type, payload);
	}

	private void send(UUID key, String type, String payload) {
		kafka.send("payment.commands", 0, key.toString(), """
				{"messageId":"%s","correlationId":"%s","type":"%s","version":1,"occurredAt":"%s","payload":%s}"""
			.formatted(UUID.randomUUID(), key, type, Instant.now(), payload)).join();
	}

	/** Tüm komutlar aynı bölüme gider: sonradan gönderilen işlendiyse öncekiler de işlenmiştir. */
	private void waitForEarlierMessages() {
		UUID marker = UUID.randomUUID();
		send(marker, "CreatePayment", """
				{"orderId":"%s","userId":"%s","amount":1,"currency":"TRY","expiresAt":"%s"}""".formatted(marker,
				userId, Instant.now().plusSeconds(600)));
		waitUntil(() -> payments.findByOrderId(marker).isPresent());
	}

	private boolean sessionReady() {
		return payments.findByOrderId(orderId).filter(Payment::isPayable).isPresent();
	}

	private Payment payment() {
		return payments.findByOrderId(orderId).orElseThrow();
	}

	private ResultActions session(UUID user) throws Exception {
		return mvc.perform(get("/api/v1/payments/{id}/session", orderId)
			.with(jwt().jwt(token -> token.claims(claims -> claims.putAll(Map.of("sub", user.toString()))))));
	}

	private static void waitUntil(BooleanSupplier condition) {
		Instant deadline = Instant.now().plusSeconds(20);
		while (!condition.getAsBoolean()) {
			assertThat(Instant.now()).as("20 saniyede gerçekleşmedi").isBefore(deadline);
			try {
				Thread.sleep(100);
			}
			catch (InterruptedException ex) {
				throw new IllegalStateException(ex);
			}
		}
	}

}
