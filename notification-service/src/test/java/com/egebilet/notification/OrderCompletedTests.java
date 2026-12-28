package com.egebilet.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.web.servlet.MockMvc;

/** Mesajı gerçek Kafka üzerinden göndererek sözleşmeyi (docs/mimari-akis.md) dener. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class OrderCompletedTests {

	/** Aynı anahtar aynı partition'a gider; böylece mesajlar gönderildikleri sırayla işlenir. */
	private static final String KEY = "ayni-partition";

	@Autowired
	private KafkaTemplate<String, String> kafka;

	@Autowired
	private NotificationRepository notifications;

	@Autowired
	private MockMvc mvc;

	private final UUID orderId = UUID.randomUUID();

	private final UUID messageId = UUID.randomUUID();

	@BeforeEach
	void clear() {
		notifications.deleteAll();
	}

	@Test
	void createsRecordAndMarksItSent() {
		send(message(messageId, orderId));

		awaitRecord(orderId);
		assertThat(notifications.findAll()).singleElement().satisfies(record -> {
			assertThat(record.getOrderId()).isEqualTo(orderId);
			assertThat(record.getMessageId()).isEqualTo(messageId);
			assertThat(record.getEmail()).isEqualTo("ayse@example.com");
			assertThat(record.getSentAt()).isAfterOrEqualTo(record.getCreatedAt());
		});
	}

	@Test
	void repeatedMessageOrOrderCreatesSingleRecord() {
		send(message(messageId, orderId));
		send(message(messageId, orderId));
		send(message(UUID.randomUUID(), orderId));

		awaitEarlierMessagesProcessed();
		assertThat(notifications.findAll()).filteredOn(record -> record.getOrderId().equals(orderId))
			.singleElement()
			.satisfies(record -> assertThat(record.getMessageId()).isEqualTo(messageId));
	}

	@Test
	void unknownFieldsAreIgnored() {
		send(message(messageId, orderId).replace("\"version\"", "\"yeniAlan\":true,\"version\"")
			.replace("\"email\"", "\"yeniAlan\":{\"a\":1},\"email\""));

		awaitRecord(orderId);
	}

	@Test
	void otherMessageTypesAreIgnored() {
		send(message(messageId, orderId).replace("OrderCompleted", "BaskaMesaj"));

		awaitEarlierMessagesProcessed();
		assertThat(notifications.findByOrderId(orderId)).isEmpty();
	}

	@ParameterizedTest
	@ValueSource(strings = { "{bozuk", "null", "{}",
			"""
			{"messageId":"6f1c1a52-0000-4000-8000-000000000001","type":"OrderCompleted","version":1}""",
			"""
			{"messageId":"6f1c1a52-0000-4000-8000-000000000001","type":"OrderCompleted","version":1,"payload":
			{"orderId":"6f1c1a52-0000-4000-8000-000000000002","email":"a@example.com","eventTitle":"x","ticketCodes":[]}}""",
			"""
			{"messageId":"6f1c1a52-0000-4000-8000-000000000001","type":"OrderCompleted","version":1,"payload":
			{"orderId":"6f1c1a52-0000-4000-8000-000000000002","email":" ","eventTitle":"x","ticketCodes":["A"]}}""" })
	void invalidMessageDoesNotBlockNextOnes(String invalid) {
		send(invalid);

		UUID next = awaitEarlierMessagesProcessed();
		assertThat(notifications.findAll()).singleElement()
			.satisfies(record -> assertThat(record.getOrderId()).isEqualTo(next));
	}

	@Test
	void healthIsUp() throws Exception {
		mvc.perform(get("/actuator/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
	}

	/** Sona geçerli bir mesaj ekler; kaydı oluştuysa öncekiler de işlenmiştir. */
	private UUID awaitEarlierMessagesProcessed() {
		UUID last = UUID.randomUUID();
		send(message(UUID.randomUUID(), last));
		awaitRecord(last);
		return last;
	}

	private void awaitRecord(UUID id) {
		await().atMost(Duration.ofSeconds(20))
			.untilAsserted(() -> assertThat(notifications.findByOrderId(id))
				.hasValueSatisfying(record -> assertThat(record.getStatus()).isEqualTo(NotificationStatus.SENT)));
	}

	private void send(String message) {
		kafka.send("order.events", KEY, message).join();
	}

	private static String message(UUID messageId, UUID orderId) {
		return """
				{"messageId":"%s","correlationId":"%s","type":"OrderCompleted","version":1,
				"occurredAt":"2026-12-28T17:00:00Z","payload":{"orderId":"%s","email":"ayse@example.com",
				"eventTitle":"Kordon Caz Gecesi","ticketCodes":["EGE-1","EGE-2"]}}""".formatted(messageId, orderId, orderId);
	}

}
