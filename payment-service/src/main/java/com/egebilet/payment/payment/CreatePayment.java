package com.egebilet.payment.payment;

import java.time.Instant;
import java.util.UUID;

/** Order'dan gelen komut (docs/mimari-akis.md). Tutar kuruş cinsindendir. */
public record CreatePayment(UUID orderId, UUID userId, long amount, String currency, Instant expiresAt) {
}
