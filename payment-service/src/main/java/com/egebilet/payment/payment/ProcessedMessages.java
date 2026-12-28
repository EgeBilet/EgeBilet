package com.egebilet.payment.payment;

import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** İşlenen messageId kayıtları. Kayıt, durum değişikliğiyle aynı veritabanı işleminde yazılır. */
@Repository
class ProcessedMessages {

	private final JdbcClient jdbc;

	ProcessedMessages(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	boolean contains(UUID messageId) {
		return jdbc.sql("select count(*) from processed_messages where message_id = ?")
			.param(messageId)
			.query(Integer.class)
			.single() > 0;
	}

	void add(UUID messageId) {
		jdbc.sql("insert into processed_messages (message_id) values (?) on conflict do nothing")
			.param(messageId)
			.update();
	}

}
