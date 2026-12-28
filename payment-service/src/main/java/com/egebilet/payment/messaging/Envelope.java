package com.egebilet.payment.messaging;

import java.time.Instant;
import java.util.UUID;

import tools.jackson.databind.JsonNode;

/** Tüm mesajların ortak zarfı (docs/mimari-akis.md). */
record Envelope(UUID messageId, UUID correlationId, String type, int version, Instant occurredAt, JsonNode payload) {
}
