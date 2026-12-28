package com.egebilet.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Kaydedilmiş etkinliği Kafka'ya duyurur. Mesaj doğrudan gönderilir: Kafka kapalıysa etkinlik
 * kayıtlı kalır ama mesaj kaybolur ve loga yazılır. Bunu outbox (MSG-02) çözecek.
 */
@Component
class EventPublisher {

	static final String TOPIC = "event.events";

	private static final Logger log = LoggerFactory.getLogger(EventPublisher.class);

	private final KafkaTemplate<String, String> kafka;

	private final JsonMapper json;

	EventPublisher(KafkaTemplate<String, String> kafka, JsonMapper json) {
		this.kafka = kafka;
		this.json = json;
	}

	void publish(Event event) {
		EventPublished message = EventPublished.of(event);
		try {
			kafka.send(TOPIC, message.correlationId().toString(), json.writeValueAsString(message))
				.whenComplete((result, ex) -> {
					if (ex != null) {
						logFailure(message, ex);
					}
				});
		}
		catch (RuntimeException ex) {
			// Etkinlik kaydedildi; istemciye hata dönülürse yeniden dener ve etkinlik iki kez eklenir.
			logFailure(message, ex);
		}
	}

	private static void logFailure(EventPublished message, Throwable ex) {
		log.error("EventPublished gönderilemedi, correlationId={}, messageId={}", message.correlationId(),
				message.messageId(), ex);
	}

}
