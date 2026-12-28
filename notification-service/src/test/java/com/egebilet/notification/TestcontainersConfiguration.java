package com.egebilet.notification;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

@TestConfiguration(proxyBeanMethods = false)
class TestcontainersConfiguration {

	@Bean
	@ServiceConnection
	PostgreSQLContainer postgresContainer() {
		return new PostgreSQLContainer("postgres:17");
	}

	@Bean
	@ServiceConnection
	KafkaContainer kafkaContainer() {
		return new KafkaContainer("apache/kafka:4.3.2");
	}

	@Bean
	GenericContainer<?> mailpitContainer() {
		return new GenericContainer<>("axllent/mailpit:v1.32").withExposedPorts(1025, 8025)
			.waitingFor(Wait.forHttp("/readyz").forPort(8025));
	}

	@Bean
	DynamicPropertyRegistrar mailpitProperties(GenericContainer<?> mailpitContainer) {
		return registry -> {
			registry.add("spring.mail.host", mailpitContainer::getHost);
			registry.add("spring.mail.port", () -> mailpitContainer.getMappedPort(1025));
			registry.add("test.mailpit.url",
					() -> "http://" + mailpitContainer.getHost() + ":" + mailpitContainer.getMappedPort(8025));
		};
	}

	/** Compose'da topic'leri kafka-init oluşturur; testte biz oluştururuz. */
	@Bean
	NewTopic orderEventsTopic() {
		return TopicBuilder.name("order.events").partitions(3).build();
	}

}
