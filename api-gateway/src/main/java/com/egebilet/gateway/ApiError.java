package com.egebilet.gateway;

import java.util.UUID;

/** Tüm servislerin ortak hata gövdesi (docs/mimari-akis.md). */
record ApiError(String code, String message, String correlationId) {

	static ApiError of(String code, String message) {
		return new ApiError(code, message, UUID.randomUUID().toString());
	}

	static ApiError serviceUnavailable() {
		return of("SERVICE_UNAVAILABLE", "Servis şu anda yanıt vermiyor. Lütfen tekrar deneyin.");
	}

}
