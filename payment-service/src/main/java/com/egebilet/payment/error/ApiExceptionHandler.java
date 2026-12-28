package com.egebilet.payment.error;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

	@ExceptionHandler(Exception.class)
	@ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
	ApiError unexpected(Exception ex) {
		ApiError error = ApiError.of("INTERNAL_ERROR", "Beklenmeyen bir hata oluştu.");
		log.error("Beklenmeyen hata, correlationId={}", error.correlationId(), ex);
		return error;
	}

	@ExceptionHandler(SessionNotFoundException.class)
	@ResponseStatus(HttpStatus.NOT_FOUND)
	ApiError sessionNotFound() {
		return ApiError.of("SESSION_NOT_FOUND", "Ödeme oturumu hazır değil veya kapatıldı.");
	}

	@Override
	protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		ApiError error = switch (status.value()) {
			case 400 -> ApiError.of("VALIDATION", "İstek geçersiz.");
			case 403 -> ApiError.of("FORBIDDEN", "Bu işlem için yetkiniz yok.");
			case 404 -> ApiError.of("NOT_FOUND", "Kayıt bulunamadı.");
			default -> ApiError.of("HTTP_" + status.value(), "İstek işlenemedi.");
		};
		return new ResponseEntity<>(error, headers, status);
	}

}
