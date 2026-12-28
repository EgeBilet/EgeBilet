package com.egebilet.payment.provider;

import java.util.Optional;

import com.egebilet.payment.payment.PaymentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * iyzico'nun ödeme bildirimi. Bildirim yalnızca haberdir: imzası doğrulansa da sonuç iyzico'ya sorularak öğrenilir.
 */
@RestController
@Profile("iyzico")
class IyzicoWebhookController {

	private static final Logger log = LoggerFactory.getLogger(IyzicoWebhookController.class);

	private final IyzicoPaymentProvider iyzico;

	private final PaymentService payments;

	IyzicoWebhookController(IyzicoPaymentProvider iyzico, PaymentService payments) {
		this.iyzico = iyzico;
		this.payments = payments;
	}

	/** Sonuç kaydedilemezse hata döner; iyzico bildirimi sonra yeniden gönderir. */
	@PostMapping("/api/v1/payments/webhook")
	void webhook(@RequestHeader(name = "X-IYZ-SIGNATURE-V3", required = false) String signature,
			@RequestBody String body) {
		JsonNode notification = read(body);
		if (!iyzico.isAuthentic(notification, signature)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
		}
		String token = notification.path("token").asString("");
		if (payments.findByProviderReference(token).isEmpty()) {
			log.warn("Bilinmeyen oturum için bildirim geldi, atlandı");
			return;
		}
		// Reddedilen tek kart denemesi PaymentFailed üretmez: kullanıcı aynı sayfada yeniden deneyebilir.
		Optional<String> providerPaymentId = iyzico.findSuccessfulPayment(token);
		providerPaymentId.ifPresent(id -> payments.succeed(token, id));
	}

	private static JsonNode read(String body) {
		try {
			return JsonMapper.shared().readTree(body);
		}
		catch (JacksonException ex) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
		}
	}

}
