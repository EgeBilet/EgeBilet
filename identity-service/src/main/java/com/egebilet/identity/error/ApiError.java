package com.egebilet.identity.error;

import java.util.UUID;

/** Tüm servislerin ortak hata gövdesi (docs/mimari-akis.md). */
public record ApiError(String code, String message, String correlationId) {

	public static ApiError of(String code, String message) {
		return new ApiError(code, message, UUID.randomUUID().toString());
	}

}
