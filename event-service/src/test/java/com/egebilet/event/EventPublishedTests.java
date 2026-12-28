package com.egebilet.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Mesajı gerçek Kafka'dan okuyarak sözleşmeyle (docs/mimari-akis.md) karşılaştırır. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class EventPublishedTests {

	private static final String ORGANIZER_ID = "6f1c1a52-0000-4000-8000-000000000001";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private EventRepository events;

	@Autowired
	private JsonMapper json;

	@Autowired
	private ConsumerFactory<String, String> consumers;

	private Consumer<String, String> consumer;

	@BeforeEach
	void subscribe() {
		events.deleteAll();
		consumer = consumers.createConsumer("test-" + UUID.randomUUID(), null);
		consumer.subscribe(List.of(EventPublisher.TOPIC));
		// Önceki testlerin mesajlarını geç.
		KafkaTestUtils.getRecords(consumer, Duration.ofSeconds(3));
	}

	@AfterEach
	void close() {
		consumer.close();
	}

	@Test
	void createdEventIsPublished() throws Exception {
		String response = create("Yaz Konseri ğüşıöç", "ORGANIZER").andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString();
		String eventId = json.readTree(response).get("id").asString();

		ConsumerRecord<String, String> record = KafkaTestUtils.getSingleRecord(consumer, EventPublisher.TOPIC,
				Duration.ofSeconds(10));
		assertThat(record.key()).isEqualTo(eventId);

		JsonNode message = json.readTree(record.value());
		assertThat(message.propertyNames()).containsExactlyInAnyOrder("messageId", "correlationId", "type", "version",
				"occurredAt", "payload");
		assertThat(UUID.fromString(message.get("messageId").asString())).isNotNull();
		assertThat(message.get("correlationId").asString()).isEqualTo(eventId);
		assertThat(message.get("type").asString()).isEqualTo("EventPublished");
		assertThat(message.get("version").asInt()).isEqualTo(1);
		assertThat(message.get("occurredAt").asString()).endsWith("Z");
		assertThat(Instant.parse(message.get("occurredAt").asString())).isBeforeOrEqualTo(Instant.now());
		assertThat(json.convertValue(message.get("payload"), Map.class)).isEqualTo(Map.of("eventId", eventId,
				"organizerId", ORGANIZER_ID, "title", "Yaz Konseri ğüşıöç", "startsAt", "2027-01-15T17:00:00Z"));
	}

	@Test
	void rejectedRequestIsNotPublished() throws Exception {
		create("Yaz Konseri", "USER").andExpect(status().isForbidden());
		create(" ", "ORGANIZER").andExpect(status().isBadRequest());

		assertThat(KafkaTestUtils.getRecords(consumer, Duration.ofSeconds(2)).isEmpty()).isTrue();
	}

	@Test
	void unreachableKafkaDoesNotBreakPublisher() {
		var producers = new DefaultKafkaProducerFactory<String, String>(
				Map.of("bootstrap.servers", "localhost:1", "max.block.ms", 200), new StringSerializer(),
				new StringSerializer());
		try {
			Event event = events.save(new Event(UUID.fromString(ORGANIZER_ID), "Yaz Konseri",
					Instant.parse("2027-01-15T17:00:00Z"), "İzmir Arena", "Açık hava"));

			new EventPublisher(new KafkaTemplate<>(producers), json).publish(event);

			assertThat(events.existsById(event.getId())).isTrue();
		}
		finally {
			producers.destroy();
		}
	}

	private ResultActions create(String title, String role) throws Exception {
		String body = """
				{"title":"%s","startsAt":"2027-01-15T17:00:00Z","venue":"İzmir Arena","description":"Açık hava"}"""
			.formatted(title);
		return mvc.perform(post("/api/v1/events").contentType(MediaType.APPLICATION_JSON)
			.content(body)
			.with(jwt().jwt(token -> token.subject(ORGANIZER_ID))
				.authorities(new SimpleGrantedAuthority("ROLE_" + role))));
	}

}
