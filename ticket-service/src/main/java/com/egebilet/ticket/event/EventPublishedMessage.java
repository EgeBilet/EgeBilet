package com.egebilet.ticket.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.UUID;

// event.events kanalındaki EventPublished mesajı (docs/mimari-akis.md

@JsonIgnoreProperties(ignoreUnknown = true)
public record EventPublishedMessage(String messageId, String type, Payload payload) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Payload(UUID eventId, UUID organizerId, String title, Instant startsAt){}
}