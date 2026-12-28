package com.egebilet.payment.provider;

/** Sağlayıcı isteği reddetti. */
class ProviderException extends RuntimeException {

	ProviderException(String message) {
		super(message);
	}

}
