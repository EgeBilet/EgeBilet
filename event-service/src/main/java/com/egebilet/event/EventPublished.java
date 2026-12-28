package com.egebilet.event;

import java.time.Instant;
import java.util.UUID;

/** {@code event.events} topic'ine yazılan mesaj ve zarfı (docs/mimari-akis.md, Mesaj sözleşmeleri). */
record EventPublished(UUID messageId, UUID correlationId, String type, int version, Instant occurredAt,
		Payload payload) {

	static EventPublished of(Event event) {
		return new EventPublished(UUID.randomUUID(), event.getId(), "EventPublished", 1, Instant.now(),
				new Payload(event.getId(), event.getOrganizerId(), event.getTitle(), event.getStartsAt()));
	}

	record Payload(UUID eventId, UUID organizerId, String title, Instant startsAt) {
	}

}
