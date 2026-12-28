package com.egebilet.notification;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class NotificationService {

	private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

	private final NotificationRepository notifications;

	NotificationService(NotificationRepository notifications) {
		this.notifications = notifications;
	}

	/**
	 * Sipariş için gönderim kaydı açar. Aynı mesaj veya aynı sipariş yeniden gelirse ikinci kayıt
	 * oluşmaz; order_id sütunu veritabanında da benzersizdir.
	 */
	@Transactional
	void handle(UUID messageId, OrderCompleted order) {
		if (notifications.findByOrderId(order.orderId()).isPresent()) {
			log.info("Sipariş için kayıt zaten var, mesaj atlandı: orderId={}, messageId={}", order.orderId(),
					messageId);
			return;
		}
		notifications.save(new Notification(order.orderId(), messageId, order.email()));
		log.info("Gönderim kaydı oluşturuldu: orderId={}, bilet sayısı={}", order.orderId(),
				order.ticketCodes().size());
	}

}
