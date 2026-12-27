package com.egebilet.payment.payment;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
class PaymentController {

	private final PaymentService payments;

	PaymentController(PaymentService payments) {
		this.payments = payments;
	}

	/** Oturum henüz hazır değilse, kapatıldıysa veya süresi dolduysa 404; web tekrar sorar. */
	@GetMapping("/api/v1/payments/{orderId}/session")
	SessionResponse session(@AuthenticationPrincipal Jwt user, @PathVariable UUID orderId) {
		Payment payment = payments.findByOrderId(orderId)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		if (!payment.getUserId().toString().equals(user.getSubject())) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN);
		}
		if (!payment.isPayable()) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND);
		}
		return new SessionResponse(payment.getPaymentUrl());
	}

	record SessionResponse(String paymentUrl) {
	}

}
