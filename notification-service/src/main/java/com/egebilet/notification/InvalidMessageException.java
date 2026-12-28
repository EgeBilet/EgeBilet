package com.egebilet.notification;

/** Mesaj bozuk veya zorunlu alanı eksik; tekrar denemek sonucu değiştirmez. */
class InvalidMessageException extends RuntimeException {

	InvalidMessageException(String message) {
		super(message);
	}

	InvalidMessageException(String message, Throwable cause) {
		super(message, cause);
	}

}
