package com.egebilet.payment.messaging;

import java.util.List;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Bekleyen mesajları saniyede bir, kayıt sırasıyla gönderir. Teslim "en az bir kez"dir. */
@Component
@EnableScheduling
class OutboxPublisher {

	private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

	private final JdbcClient jdbc;

	private final KafkaTemplate<String, String> kafka;

	OutboxPublisher(JdbcClient jdbc, KafkaTemplate<String, String> kafka) {
		this.jdbc = jdbc;
		this.kafka = kafka;
	}

	@Scheduled(fixedDelay = 1000)
	@Transactional
	public void publish() {
		for (Row row : unsent()) {
			try {
				kafka.send(row.topic(), row.messageKey(), row.payload()).get(10, TimeUnit.SECONDS);
			}
			catch (InterruptedException ex) {
				Thread.currentThread().interrupt();
				return;
			}
			catch (Exception ex) {
				// Sıra bozulmasın diye bu turda durulur; kalanlar sonraki turda gönderilir.
				log.warn("Mesaj gönderilemedi, tekrar denenecek: correlationId={}", row.messageKey(), ex);
				return;
			}
			jdbc.sql("update outbox set sent_at = now() where id = ?").param(row.id()).update();
		}
	}

	private List<Row> unsent() {
		return jdbc.sql("""
				select id, topic, message_key, payload from outbox
				where sent_at is null order by id limit 100 for update skip locked""").query(Row.class).list();
	}

	record Row(long id, String topic, String messageKey, String payload) {
	}

}
