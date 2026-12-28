package com.egebilet.payment.payment;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.egebilet.payment.messaging.Outbox;
import com.egebilet.payment.provider.PaymentProvider;
import com.egebilet.payment.provider.ProviderSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class PaymentService {

	private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

	private final PaymentRepository payments;

	private final ProcessedMessages processedMessages;

	private final PaymentProvider provider;

	private final Outbox outbox;

	private final TransactionTemplate transaction;

	PaymentService(PaymentRepository payments, ProcessedMessages processedMessages, PaymentProvider provider,
			Outbox outbox, TransactionTemplate transaction) {
		this.payments = payments;
		this.processedMessages = processedMessages;
		this.provider = provider;
		this.outbox = outbox;
		this.transaction = transaction;
	}

	/**
	 * Ödemeyi kaydeder ve sağlayıcıda oturum açar. Komut tekrar gelirse ikinci oturum açılmaz; önceki deneme
	 * oturum açılmadan yarım kaldıysa kaldığı yerden sürer. Sağlayıcı çağrısı sırasında veritabanı işlemi açık
	 * tutulmaz. Tutar 0 ise (ücretsiz bilet) sağlayıcıya gidilmez, ödeme hemen alınmış sayılır.
	 */
	public void create(UUID messageId, CreatePayment command) {
		if (processedMessages.contains(messageId)) {
			return;
		}
		if (!Instant.now().isBefore(command.expiresAt())) {
			log.info("Süresi geçmiş CreatePayment için oturum açılmadı, correlationId={}", command.orderId());
			processedMessages.add(messageId);
			return;
		}
		Payment payment = payments.findByOrderId(command.orderId())
			.orElseGet(() -> payments.saveAndFlush(new Payment(command.orderId(), command.userId(), command.amount(),
					command.currency(), command.expiresAt())));
		if (payment.getStatus() != PaymentStatus.PENDING || payment.getPaymentUrl() != null) {
			processedMessages.add(messageId);
			return;
		}
		if (payment.getAmount() == 0) {
			transaction.executeWithoutResult(status -> {
				recordSuccess(payment, null);
				processedMessages.add(messageId);
			});
			return;
		}
		ProviderSession session = provider.openSession(payment);
		transaction.executeWithoutResult(status -> {
			payments.attachSession(payment.getId(), session.reference(), session.paymentUrl());
			processedMessages.add(messageId);
		});
	}

	/** Bekleyen ödemeyi kapatır; ödeme zaten sonuçlandıysa bir şey yapmaz. */
	public void cancel(UUID messageId, UUID orderId) {
		transaction.executeWithoutResult(status -> {
			payments.cancelPending(orderId);
			processedMessages.add(messageId);
		});
	}

	/** Ödeme alındı. Bildirim tekrar gelirse ikinci PaymentSucceeded yazılmaz. */
	public void succeed(String providerReference, String providerPaymentId) {
		Payment payment = require(providerReference);
		transaction.executeWithoutResult(status -> recordSuccess(payment, providerPaymentId));
	}

	private void recordSuccess(Payment payment, String providerPaymentId) {
		if (payments.markSucceeded(payment.getId(), providerPaymentId) == 1) {
			outbox.add("PaymentSucceeded", payment.getOrderId(),
					Map.of("orderId", payment.getOrderId(), "paymentId", payment.getId()));
		}
	}

	/** Oturum kesin olarak başarısız oldu; reddedilen tek kart denemesi için çağrılmaz. */
	public void fail(String providerReference) {
		Payment payment = require(providerReference);
		transaction.executeWithoutResult(status -> {
			if (payments.markFailed(payment.getId()) == 1) {
				outbox.add("PaymentFailed", payment.getOrderId(),
						Map.of("orderId", payment.getOrderId(), "reason", "PAYMENT_FAILED"));
			}
		});
	}

	private Payment require(String providerReference) {
		return payments.findByProviderReference(providerReference).orElseThrow();
	}

	public Optional<Payment> findByOrderId(UUID orderId) {
		return payments.findByOrderId(orderId);
	}

	public Optional<Payment> findByProviderReference(String providerReference) {
		return payments.findByProviderReference(providerReference);
	}

}
