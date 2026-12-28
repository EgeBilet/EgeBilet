package com.egebilet.payment.payment;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "payments")
public class Payment {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	private UUID orderId;

	private UUID userId;

	/** Kuruş cinsinden: 150,50 TL = 15050. */
	private long amount;

	private String currency;

	@Enumerated(EnumType.STRING)
	private PaymentStatus status = PaymentStatus.PENDING;

	/** Sağlayıcıdaki oturumun kimliği; oturum açılana kadar boştur. */
	private String providerReference;

	/** Sağlayıcıdaki ödemenin kimliği; ödeme alınınca yazılır. */
	private String providerPaymentId;

	/** Kullanıcının ödeme yapacağı sayfa; oturum açılana kadar boştur. */
	private String paymentUrl;

	/** Rezervasyonun bittiği an; sonrasında ödeme adresi verilmez. */
	private Instant expiresAt;

	private Instant createdAt = Instant.now();

	protected Payment() {
	}

	public Payment(UUID orderId, UUID userId, long amount, String currency, Instant expiresAt) {
		this.orderId = orderId;
		this.userId = userId;
		this.amount = amount;
		this.currency = currency;
		this.expiresAt = expiresAt;
	}

	public UUID getId() {
		return id;
	}

	public UUID getOrderId() {
		return orderId;
	}

	public UUID getUserId() {
		return userId;
	}

	public long getAmount() {
		return amount;
	}

	public String getCurrency() {
		return currency;
	}

	public PaymentStatus getStatus() {
		return status;
	}

	public String getProviderReference() {
		return providerReference;
	}

	public String getProviderPaymentId() {
		return providerPaymentId;
	}

	public String getPaymentUrl() {
		return paymentUrl;
	}

	/** Ödeme bekleniyor, oturum hazır ve süre dolmamış. */
	public boolean isPayable() {
		return status == PaymentStatus.PENDING && paymentUrl != null && Instant.now().isBefore(expiresAt);
	}

}
