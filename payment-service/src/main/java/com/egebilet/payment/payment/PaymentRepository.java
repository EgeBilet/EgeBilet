package com.egebilet.payment.payment;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

	Optional<Payment> findByOrderId(UUID orderId);

	Optional<Payment> findByProviderReference(String providerReference);

	// Koşul veritabanında denetlenir: aynı anda gelen iki sonuçtan yalnızca biri yazılır.
	@Modifying(clearAutomatically = true)
	@Query("""
			update Payment p set p.status = :result
			where p.providerReference = :providerReference and p.status = PaymentStatus.PENDING""")
	int completePending(String providerReference, PaymentStatus result);

}
