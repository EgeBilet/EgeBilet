package com.egebilet.notification;

import java.time.Instant;
import java.util.UUID;

import tools.jackson.databind.JsonNode;

/** Tüm mesajların ortak zarfı (docs/mimari-akis.md, Mesaj sözleşmeleri). */
record Envelope(UUID messageId, UUID correlationId, String type, int version, Instant occurredAt, JsonNode payload) {

}
