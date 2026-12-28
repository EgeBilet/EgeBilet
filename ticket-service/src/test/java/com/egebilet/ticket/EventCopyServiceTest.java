package com.egebilet.ticket;

import com.egebilet.ticket.event.EventCopy;
import com.egebilet.ticket.event.EventCopyRepository;
import com.egebilet.ticket.event.EventCopyService;
import com.egebilet.ticket.event.EventPublishedMessage;
import com.egebilet.ticket.messaging.ProcessedMessageRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

// Kafka dinleyicisini kapatıyoruz; servisi doğrudan çağırıp test ediyoruz.
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "spring.kafka.listener.auto-startup=false")
class EventCopyServiceTests {

    @Autowired
    EventCopyService service;

    @Autowired
    EventCopyRepository eventCopies;

    @Autowired
    ProcessedMessageRepository processedMessages;

    @Test
    void etkinlikKopyasiKaydedilir() {
        UUID eventId = UUID.randomUUID();
        UUID organizerId = UUID.randomUUID();

        service.handle(message(UUID.randomUUID().toString(), eventId, organizerId, "Ege Konseri"));

        EventCopy copy = eventCopies.findById(eventId).orElseThrow();
        assertThat(copy.getOrganizerId()).isEqualTo(organizerId);
        assertThat(copy.getTitle()).isEqualTo("Ege Konseri");
    }

    @Test
    void ayniMesajIkinciKezIslenmez() {
        UUID eventId = UUID.randomUUID();
        String messageId = UUID.randomUUID().toString();

        service.handle(message(messageId, eventId, UUID.randomUUID(), "İlk başlık"));
        // Aynı messageId ile farklı içerik gelse bile atlanmalı
        service.handle(message(messageId, eventId, UUID.randomUUID(), "İkinci başlık"));

        assertThat(eventCopies.findById(eventId).orElseThrow().getTitle()).isEqualTo("İlk başlık");
        assertThat(processedMessages.existsById(messageId)).isTrue();
    }

    private static EventPublishedMessage message(String messageId, UUID eventId, UUID organizerId, String title) {
        return new EventPublishedMessage(messageId, "EventPublished",
                new EventPublishedMessage.Payload(eventId, organizerId, title, Instant.parse("2027-01-15T17:00:00Z")));
    }
}