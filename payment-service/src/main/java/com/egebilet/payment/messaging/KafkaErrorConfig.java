package com.egebilet.payment.messaging;

import org.apache.kafka.common.TopicPartition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.ExponentialBackOff;

/** İşlenemeyen mesaj: 1, 2, 4 saniye arayla 3 tekrar, sonra "topic.dlt". Bozuk mesaj tekrar denenmez. */
@Configuration
class KafkaErrorConfig {

	private static final Logger log = LoggerFactory.getLogger(KafkaErrorConfig.class);

	@Bean
	DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<?, ?> kafka) {
		var deadLetter = new DeadLetterPublishingRecoverer(kafka, (record, ex) -> {
			log.error("Mesaj işlenemedi, dead-letter'a yazılıyor: topic={}, correlationId={}", record.topic(),
					record.key(), ex);
			return new TopicPartition(record.topic() + ".dlt", record.partition());
		});
		var backOff = new ExponentialBackOff(1000, 2);
		backOff.setMaxAttempts(3);
		var handler = new DefaultErrorHandler(deadLetter, backOff);
		handler.addNotRetryableExceptions(InvalidMessageException.class);
		return handler;
	}

}
