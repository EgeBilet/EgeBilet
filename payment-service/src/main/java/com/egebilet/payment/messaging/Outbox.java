package com.egebilet.payment.messaging;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import tools.jackson.databind.json.JsonMapper;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Mesajı, onu doğuran değişiklikle aynı veritabanı işleminde kaydeder. Kafka'ya OutboxPublisher gönderir. */
@Repository
public class Outbox {

	private static final String TOPIC = "payment.events";

	private final JsonMapper json = JsonMapper.shared();

	private final JdbcClient jdbc;

	Outbox(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public void add(String type, UUID orderId, Map<String, ?> payload) {
		UUID messageId = UUID.randomUUID();
		var envelope = new Envelope(messageId, orderId, type, 1, Instant.now(), json.valueToTree(payload));
		jdbc.sql("insert into outbox (message_id, topic, message_key, payload) values (?, ?, ?, ?)")
			.params(messageId, TOPIC, orderId.toString(), json.writeValueAsString(envelope))
			.update();
	}

}
