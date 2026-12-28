package com.egebilet.payment.provider;

import com.egebilet.payment.payment.Payment;

/** Ödeme sağlayıcısı. Hangisinin kullanılacağı Spring profiliyle seçilir. */
public interface PaymentProvider {

	ProviderSession openSession(Payment payment);

}
