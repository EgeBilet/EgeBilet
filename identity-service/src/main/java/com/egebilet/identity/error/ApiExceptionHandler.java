package com.egebilet.identity.error;

import java.util.stream.Collectors;

import com.egebilet.identity.auth.BadCredentialsException;
import com.egebilet.identity.user.EmailTakenException;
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
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

	@ExceptionHandler(EmailTakenException.class)
	@ResponseStatus(HttpStatus.CONFLICT)
	ApiError emailTaken() {
		return ApiError.of("EMAIL_TAKEN", "Bu e-posta zaten kayıtlı.");
	}

	@ExceptionHandler(BadCredentialsException.class)
	@ResponseStatus(HttpStatus.UNAUTHORIZED)
	ApiError badCredentials() {
		return ApiError.of("BAD_CREDENTIALS", "E-posta veya parola hatalı.");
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

	/** Spring'in kendi hataları (bozuk JSON, yanlış yöntem, bilinmeyen adres) da ortak gövdeyle döner. */
	@Override
	protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		ApiError error = status.value() == 400 ? ApiError.of("VALIDATION", "İstek gövdesi geçersiz.")
				: ApiError.of("HTTP_" + status.value(), "İstek işlenemedi.");
		return new ResponseEntity<>(error, headers, status);
	}

}
