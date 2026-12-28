package com.egebilet.notification;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Gönderim kaydı: bir siparişin e-postası gönderildi mi? */
@Entity
@Table(name = "notifications")
public class Notification {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(nullable = false, updatable = false)
	private UUID orderId;

	@Column(nullable = false, updatable = false)
	private UUID messageId;

	@Column(nullable = false, updatable = false)
	private String email;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private NotificationStatus status = NotificationStatus.PENDING;

	@Column(nullable = false, updatable = false)
	private Instant createdAt = Instant.now();

	/** E-posta gönderilene kadar boştur. */
	private Instant sentAt;

	protected Notification() {
		// JPA için
	}

	public Notification(UUID orderId, UUID messageId, String email) {
		this.orderId = orderId;
		this.messageId = messageId;
		this.email = email;
	}

	void markSent() {
		this.status = NotificationStatus.SENT;
		this.sentAt = Instant.now();
	}

	public UUID getId() {
		return id;
	}

	public UUID getOrderId() {
		return orderId;
	}

	public UUID getMessageId() {
		return messageId;
	}

	public String getEmail() {
		return email;
	}

	public NotificationStatus getStatus() {
		return status;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getSentAt() {
		return sentAt;
	}

}
