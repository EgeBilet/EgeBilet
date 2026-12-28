package com.egebilet.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/** {@code order.events} topic'ini dinler, mesajı sözleşmeye göre doğrular ve işlenmesi için iletir. */
@Component
class OrderEventsListener {

	private static final Logger log = LoggerFactory.getLogger(OrderEventsListener.class);

	private final JsonMapper json;

	private final NotificationService notifications;

	OrderEventsListener(JsonMapper json, NotificationService notifications) {
		this.json = json;
		this.notifications = notifications;
	}

	@KafkaListener(topics = "order.events")
	void onMessage(String message) {
		try {
			Envelope envelope = json.readValue(message, Envelope.class);
			require(envelope != null && envelope.type() != null, "type zorunlu");
			if (!"OrderCompleted".equals(envelope.type())) {
				log.debug("Tanınmayan mesaj atlandı: type={}, correlationId={}", envelope.type(),
						envelope.correlationId());
				return;
			}
			require(envelope.messageId() != null && envelope.payload() != null, "messageId ve payload zorunlu");
			OrderCompleted order = json.treeToValue(envelope.payload(), OrderCompleted.class);
			validate(order);
			notifications.handle(envelope.messageId(), order);
		}
		catch (JacksonException ex) {
			throw new InvalidMessageException("Mesaj okunamadı", ex);
		}
	}

	private static void validate(OrderCompleted order) {
		require(order != null && order.orderId() != null, "orderId zorunlu");
		require(hasText(order.email()), "email zorunlu");
		require(hasText(order.eventTitle()), "eventTitle zorunlu");
		require(order.ticketCodes() != null && !order.ticketCodes().isEmpty()
				&& order.ticketCodes().stream().allMatch(OrderEventsListener::hasText), "ticketCodes zorunlu");
	}

	private static boolean hasText(String value) {
		return value != null && !value.isBlank();
	}

	private static void require(boolean condition, String message) {
		if (!condition) {
			throw new InvalidMessageException(message);
		}
	}

}
