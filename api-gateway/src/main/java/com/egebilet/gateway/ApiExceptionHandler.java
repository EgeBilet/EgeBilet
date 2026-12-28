package com.egebilet.gateway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Gateway'in kendi hataları. Servislerden gelen hata yanıtları değiştirilmeden iletilir. */
@RestControllerAdvice
class ApiExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

	/** Servis kapalı veya zamanında yanıt vermedi. */
	@ExceptionHandler(ResourceAccessException.class)
	@ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
	ApiError serviceUnavailable(ResourceAccessException ex) {
		ApiError error = ApiError.of("SERVICE_UNAVAILABLE", "Servis şu anda yanıt vermiyor. Lütfen tekrar deneyin.");
		log.warn("Servise ulaşılamadı, correlationId={}: {}", error.correlationId(), ex.getMessage());
		return error;
	}

	/** Hiçbir yönlendirme kuralına uymayan yol. */
	@ExceptionHandler(NoResourceFoundException.class)
	@ResponseStatus(HttpStatus.NOT_FOUND)
	ApiError notFound() {
		return ApiError.of("NOT_FOUND", "Böyle bir adres yok.");
	}

}
