package com.egebilet.payment.messaging;

/** Mesaj bozuk veya zorunlu alanı eksik; tekrar denemek sonucu değiştirmez. */
class InvalidMessageException extends RuntimeException {

	InvalidMessageException(String message, Throwable cause) {
		super(message, cause);
	}

}
