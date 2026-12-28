package com.egebilet.event;

import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

	/** UUID olmayan bir kimlik de "böyle bir etkinlik yok" demektir. */
	@ExceptionHandler({ EventNotFoundException.class, MethodArgumentTypeMismatchException.class })
	@ResponseStatus(HttpStatus.NOT_FOUND)
	ApiError eventNotFound() {
		return ApiError.of("EVENT_NOT_FOUND", "Etkinlik bulunamadı.");
	}

	@ExceptionHandler(Exception.class)
	@ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
	ApiError unexpected(Exception ex) {
		ApiError error = ApiError.of("INTERNAL_ERROR", "Beklenmeyen bir hata oluştu.");
		log.error("Beklenmeyen hata, correlationId={}", error.correlationId(), ex);
		return error;
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		String message = ex.getAllErrors()
			.stream()
			.map(DefaultMessageSourceResolvable::getDefaultMessage)
			.sorted()
			.collect(Collectors.joining(" "));
		return new ResponseEntity<>(ApiError.of("VALIDATION", message), headers, status);
	}

	/** Spring'in kendi hataları (bozuk JSON, yanlış yöntem) da ortak gövdeyle döner. */
	@Override
	protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		ApiError error = status.value() == 400 ? ApiError.of("VALIDATION", "İstek gövdesi geçersiz.")
				: ApiError.of("HTTP_" + status.value(), "İstek işlenemedi.");
		return new ResponseEntity<>(error, headers, status);
	}

}
