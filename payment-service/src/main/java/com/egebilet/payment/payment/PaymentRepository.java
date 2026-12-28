package com.egebilet.payment.payment;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

/** Durum, koşullu güncellemeyle değişir: aynı anda gelen iki sonuçtan yalnızca biri yazılır. */
public interface PaymentRepository extends JpaRepository<Payment, UUID> {

	Optional<Payment> findByOrderId(UUID orderId);

	Optional<Payment> findByProviderReference(String providerReference);

	// Durum koşulu yok: arada iptal edilse bile geç gelen ödeme bu referansla bulunur.
	@Transactional
	@Modifying(clearAutomatically = true)
	@Query("update Payment p set p.providerReference = :reference, p.paymentUrl = :paymentUrl where p.id = :id")
	int attachSession(UUID id, String reference, String paymentUrl);

	@Transactional
	@Modifying(clearAutomatically = true)
	@Query("""
			update Payment p set p.status = PaymentStatus.CANCELLED
			where p.orderId = :orderId and p.status = PaymentStatus.PENDING""")
	int cancelPending(UUID orderId);

	@Transactional
	@Modifying(clearAutomatically = true)
	@Query("""
			update Payment p set p.status = :result
			where p.providerReference = :providerReference and p.status = PaymentStatus.PENDING""")
	int completePending(String providerReference, PaymentStatus result);

}
