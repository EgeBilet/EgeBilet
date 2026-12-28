package com.egebilet.ticket.event;

import com.egebilet.ticket.messaging.ProcessedMessage;
import com.egebilet.ticket.messaging.ProcessedMessageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventCopyService {
    private static final Logger log = LoggerFactory.getLogger(EventCopyService.class);

    private final EventCopyRepository eventCopies;
    private final ProcessedMessageRepository processedMessages;

    public EventCopyService(EventCopyRepository eventCopies, ProcessedMessageRepository processedMessages) {
        this.eventCopies=eventCopies;
        this.processedMessages=processedMessages;
    }
    @Transactional
    public void handle(EventPublishedMessage message) {
        if (message.messageId() == null || message.payload() == null || message.payload().eventId() == null) {
            throw new IllegalArgumentException("EventPublished mesajında zorunlu alan eksik");
        }

        //aynı mesaj ikinci kez gelirse bir şey yapma
        if (processedMessages.existsById(message.messageId())) {
            log.info("Mesaj daha önce işlenmiş, atlandı: {}", message.messageId());
            return;
        }

        EventPublishedMessage.Payload p = message.payload();
        eventCopies.findById(p.eventId()).ifPresentOrElse(
                copy -> copy.update(p.organizerId(), p.title(), p.startsAt()),
                () -> eventCopies.save(new EventCopy(p.eventId(),p.organizerId(),p.title(),p.startsAt())));
        processedMessages.save(new ProcessedMessage(message.messageId()));
        log.info("Etkinlik kopyası kaydedildi: {} ({})", p.title(), p.eventId());

    }
}