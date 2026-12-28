package com.egebilet.notification;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
class NotificationService {

	private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

	private final NotificationRepository notifications;

	private final TicketMailSender mail;

	NotificationService(NotificationRepository notifications, TicketMailSender mail) {
		this.notifications = notifications;
		this.mail = mail;
	}

	/**
	 * Sipariş için gönderim kaydı açar ve e-postayı gönderir. E-postası gitmiş sipariş yeniden
	 * gelirse atlanır; kayıt {@code PENDING} kaldıysa gönderim yeniden denenir.
	 * <p>
	 * Kayıt gönderimden önce ayrı bir işlemde yazılır, böylece gönderilemeyen siparişler tabloda
	 * görünür. Gönderimden hemen sonra çökülürse ikinci e-posta gidebilir; bu risk kabul edildi (NTF-03).
	 */
	void handle(UUID messageId, OrderCompleted order) {
		Notification notification = notifications.findByOrderId(order.orderId())
			.orElseGet(() -> notifications.save(new Notification(order.orderId(), messageId, order.email())));
		if (notification.getStatus() == NotificationStatus.SENT) {
			log.info("E-posta zaten gönderilmiş, mesaj atlandı: orderId={}, messageId={}", order.orderId(), messageId);
			return;
		}
		mail.send(order);
		notification.markSent();
		notifications.save(notification);
		log.info("E-posta gönderildi: orderId={}, bilet sayısı={}", order.orderId(), order.ticketCodes().size());
	}

}
