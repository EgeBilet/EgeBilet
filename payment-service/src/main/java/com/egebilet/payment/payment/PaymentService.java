package com.egebilet.payment.payment;

import java.util.Optional;
import java.util.UUID;

import com.egebilet.payment.provider.PaymentProvider;
import com.egebilet.payment.provider.ProviderSession;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {

	private final PaymentRepository payments;

	private final PaymentProvider provider;

	PaymentService(PaymentRepository payments, PaymentProvider provider) {
		this.payments = payments;
		this.provider = provider;
	}

	/** Önce ödeme kaydedilir: aynı siparişin ikinci isteği sağlayıcıya hiç gitmez. */
	public ProviderSession start(UUID orderId, UUID userId, long amount, String currency) {
		Payment payment = payments.saveAndFlush(new Payment(orderId, userId, amount, currency));
		ProviderSession session = provider.openSession(payment);
		payment.setProviderReference(session.reference());
		payments.save(payment);
		return session;
	}

	/** Yalnızca bekleyen ödemeyi sonuçlandırır. Ödeme daha önce sonuçlandıysa false döner. */
	@Transactional
	public boolean complete(String providerReference, PaymentStatus result) {
		return payments.completePending(providerReference, result) == 1;
	}

	public Optional<Payment> findByProviderReference(String providerReference) {
		return payments.findByProviderReference(providerReference);
	}

}
