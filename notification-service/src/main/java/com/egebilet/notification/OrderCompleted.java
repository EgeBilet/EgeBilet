package com.egebilet.notification;

import java.util.List;
import java.util.UUID;

/** Sipariş tamamlandı; Order servisi {@code order.events} topic'ine yazar (docs/mimari-akis.md). */
record OrderCompleted(UUID orderId, String email, String eventTitle, List<String> ticketCodes) {

}
