package com.egebilet.payment.messaging;

import java.util.UUID;

import com.egebilet.payment.payment.CreatePayment;
import com.egebilet.payment.payment.PaymentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Order'dan gelen ödeme komutları. */
@Component
class PaymentCommandListener {

	private static final Logger log = LoggerFactory.getLogger(PaymentCommandListener.class);

	// Tanınmayan alanlar yok sayılır (sözleşme).
	private final JsonMapper json = JsonMapper.builder()
		.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
		.build();

	private final PaymentService payments;

	PaymentCommandListener(PaymentService payments) {
		this.payments = payments;
	}

	@KafkaListener(topics = "payment.commands")
	void onCommand(String message) {
		Envelope envelope = read(message);
		switch (envelope.type()) {
			case "CreatePayment" -> payments.create(envelope.messageId(), createPayment(envelope.payload()));
			case "CancelPayment" -> payments.cancel(envelope.messageId(), orderId(envelope.payload()));
			default -> log.warn("Tanınmayan komut atlandı: type={}, correlationId={}", envelope.type(),
					envelope.correlationId());
		}
	}

	private Envelope read(String message) {
		try {
			Envelope envelope = json.readValue(message, Envelope.class);
			require(envelope != null && envelope.messageId() != null && envelope.type() != null
					&& envelope.payload() != null, "messageId, type ve payload zorunlu");
			return envelope;
		}
		catch (JacksonException ex) {
			throw new InvalidMessageException("Mesaj okunamadı", ex);
		}
	}

	private CreatePayment createPayment(JsonNode payload) {
		try {
			CreatePayment command = json.treeToValue(payload, CreatePayment.class);
			require(command.orderId() != null && command.userId() != null && command.expiresAt() != null,
					"orderId, userId ve expiresAt zorunlu");
			require(command.amount() > 0, "amount sıfırdan büyük olmalı");
			require("TRY".equals(command.currency()), "currency TRY olmalı");
			return command;
		}
		catch (JacksonException ex) {
			throw new InvalidMessageException("CreatePayment okunamadı", ex);
		}
	}

	private static UUID orderId(JsonNode payload) {
		try {
			return UUID.fromString(payload.path("orderId").asString());
		}
		catch (IllegalArgumentException ex) {
			throw new InvalidMessageException("orderId geçersiz", ex);
		}
	}

	private static void require(boolean condition, String message) {
		if (!condition) {
			throw new InvalidMessageException(message, null);
		}
	}

}
