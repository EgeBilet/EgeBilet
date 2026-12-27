package com.egebilet.payment.provider;

import java.util.UUID;

import com.egebilet.payment.payment.Payment;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Gerçek para ve kart olmadan deneme yapmak için; yalnızca "fake" profilinde çalışır. */
@Component
@Profile("fake")
class FakePaymentProvider implements PaymentProvider {

	private final String baseUrl;

	FakePaymentProvider(@Value("${payment.fake.base-url:http://localhost:8085}") String baseUrl) {
		this.baseUrl = baseUrl;
	}

	@Override
	public ProviderSession openSession(Payment payment) {
		String reference = "fake_" + UUID.randomUUID();
		return new ProviderSession(reference, baseUrl + "/fake-provider/" + reference);
	}

}
