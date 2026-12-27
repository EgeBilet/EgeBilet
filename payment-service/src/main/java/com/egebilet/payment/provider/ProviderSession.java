package com.egebilet.payment.provider;

/** @param reference sağlayıcıdaki oturum kimliği
 * @param paymentUrl kullanıcının ödeme yapacağı sayfa */
public record ProviderSession(String reference, String paymentUrl) {
}
