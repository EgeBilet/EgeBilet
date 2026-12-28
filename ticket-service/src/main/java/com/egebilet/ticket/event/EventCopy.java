package com.egebilet.ticket.event;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Event servisinden gelen etkinliğin kopyası (event_copy tablosu). */
@Entity
@Table(name = "event_copy")
public class EventCopy {

    @Id
    @Column(name = "event_id")
    private UUID eventId;

    @Column(name = "organizer_id", nullable = false)
    private UUID organizerId;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    protected EventCopy() {
        // JPA için boş constructor
    }

    public EventCopy(UUID eventId, UUID organizerId, String title, Instant startsAt) {
        this.eventId = eventId;
        this.organizerId = organizerId;
        this.title = title;
        this.startsAt = startsAt;
        this.receivedAt = Instant.now();
    }

    /** Aynı etkinlik için yeni bilgi gelirse kopyayı günceller. */
    public void update(UUID organizerId, String title, Instant startsAt) {
        this.organizerId = organizerId;
        this.title = title;
        this.startsAt = startsAt;
        this.receivedAt = Instant.now();
    }

    public UUID getEventId() { return eventId; }
    public UUID getOrganizerId() { return organizerId; }
    public String getTitle() { return title; }
    public Instant getStartsAt() { return startsAt; }
    public Instant getReceivedAt() { return receivedAt; }
}