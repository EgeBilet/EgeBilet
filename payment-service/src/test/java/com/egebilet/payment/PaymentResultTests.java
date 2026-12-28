package com.egebilet.payment;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.egebilet.payment.payment.CreatePayment;
import com.egebilet.payment.payment.Payment;
import com.egebilet.payment.payment.PaymentService;
import org.apache.kafka.clients.consumer.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/** Sonuçların payment.events topic'ine yazılması; gerçek Kafka ile. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("fake")
class PaymentResultTests {

	private final UUID orderId = UUID.randomUUID();

	@Autowired
	PaymentService service;

	@Autowired
	ConsumerFactory<String, String> consumers;

	private Payment payment;

	@BeforeEach
	void createPayment() {
		service.create(UUID.randomUUID(),
				new CreatePayment(orderId, UUID.randomUUID(), 15050, "TRY", Instant.now().plusSeconds(600)));
		payment = service.findByOrderId(orderId).orElseThrow();
	}

	@Test
	void basariliOdemeBirKezBildirilir() {
		service.succeed(payment.getProviderReference(), "p-1");
		service.succeed(payment.getProviderReference(), "p-1");

		JsonNode event = onlyEvent();
		assertThat(event.path("type").asString()).isEqualTo("PaymentSucceeded");
		assertThat(event.path("correlationId").asString()).isEqualTo(orderId.toString());
		assertThat(event.path("messageId").asString()).isNotBlank();
		assertThat(event.path("version").asInt()).isEqualTo(1);
		assertThat(event.path("occurredAt").asString()).endsWith("Z");
		assertThat(event.path("payload").path("orderId").asString()).isEqualTo(orderId.toString());
		assertThat(event.path("payload").path("paymentId").asString()).isEqualTo(payment.getId().toString());
	}

	@Test
	void basarisizOdemeBildirilir() {
		service.fail(payment.getProviderReference());

		JsonNode event = onlyEvent();
		assertThat(event.path("type").asString()).isEqualTo("PaymentFailed");
		assertThat(event.path("payload").path("reason").asString()).isEqualTo("PAYMENT_FAILED");
	}

	@Test
	void iptaldenSonraGelenOdemeDeBildirilir() {
		service.cancel(UUID.randomUUID(), orderId);
		service.succeed(payment.getProviderReference(), "p-1");

		assertThat(onlyEvent().path("type").asString()).isEqualTo("PaymentSucceeded");
	}

	/** Siparişin tüm olaylarını okur; ikinci bir olay gelmediğini görmek için ilkinden sonra 3 saniye bekler. */
	private JsonNode onlyEvent() {
		List<String> events = new ArrayList<>();
		try (Consumer<String, String> consumer = consumers.createConsumer("sonuc-" + orderId, "")) {
			consumer.subscribe(List.of("payment.events"));
			Instant deadline = Instant.now().plusSeconds(20);
			while (Instant.now().isBefore(deadline)) {
				for (var record : consumer.poll(Duration.ofMillis(200))) {
					if (orderId.toString().equals(record.key())) {
						if (events.isEmpty()) {
							deadline = Instant.now().plusSeconds(3);
						}
						events.add(record.value());
					}
				}
			}
		}
		assertThat(events).hasSize(1);
		return JsonMapper.shared().readTree(events.getFirst());
	}

}
