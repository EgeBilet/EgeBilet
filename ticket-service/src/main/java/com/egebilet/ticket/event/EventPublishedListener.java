package com.egebilet.ticket.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class EventPublishedListener {

    private static final Logger log= LoggerFactory.getLogger(EventPublishedListener.class);
    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final EventCopyService eventCopyService;

    public EventPublishedListener(EventCopyService eventCopyService) {
        this.eventCopyService = eventCopyService;
    }

    @KafkaListener(topics="event.events")
    public void onMessage(String json) {
        EventPublishedMessage message = jsonMapper.readValue(json, EventPublishedMessage.class);
        if(!"EventPublished".equals(message.type())) {
            log.debug("Bilinmeyen mesaj türü, atlandı: {}", message.type());
            return;
        }
        eventCopyService.handle(message);
    }
}