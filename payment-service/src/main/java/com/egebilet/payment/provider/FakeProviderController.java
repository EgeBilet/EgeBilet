package com.egebilet.payment.provider;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import com.egebilet.payment.payment.CreatePayment;
import com.egebilet.payment.payment.Payment;
import com.egebilet.payment.payment.PaymentService;
import com.egebilet.payment.payment.PaymentStatus;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Sağlayıcının ödeme sayfasının yerine geçer. Kart bilgisi sorulmaz. */
@RestController
@Profile("fake")
@RequestMapping("/fake-provider")
class FakeProviderController {

	private static final String HTML = "text/html;charset=UTF-8";

	private final PaymentService payments;

	FakeProviderController(PaymentService payments) {
		this.payments = payments;
	}

	@GetMapping(produces = HTML)
	String home() {
		return page("""
				<p>Sipariş servisi olmadan ödeme denemek için.</p>
				<form method="post" action="/fake-provider/demo"><button>150,50 TL deneme ödemesi aç</button></form>
				""");
	}

	@PostMapping("/demo")
	ResponseEntity<Void> demo() {
		UUID orderId = UUID.randomUUID();
		payments.create(UUID.randomUUID(),
				new CreatePayment(orderId, UUID.randomUUID(), 15050, "TRY", Instant.now().plus(Duration.ofMinutes(10))));
		return redirect(payments.findByOrderId(orderId).orElseThrow().getPaymentUrl());
	}

	@GetMapping(path = "/{reference}", produces = HTML)
	String paymentPage(@PathVariable String reference) {
		Payment payment = find(reference);
		String details = "<p>Sipariş: " + payment.getOrderId() + "</p><p>Tutar: "
				+ BigDecimal.valueOf(payment.getAmount(), 2) + " " + payment.getCurrency() + "</p><p>Durum: <b>"
				+ payment.getStatus() + "</b></p>";
		if (payment.getStatus() != PaymentStatus.PENDING) {
			return page(details);
		}
		String action = "/fake-provider/" + payment.getProviderReference();
		return page(details + "<form method=\"post\"><button formaction=\"" + action
				+ "/success\">Ödeme başarılı</button> <button formaction=\"" + action
				+ "/failure\">Ödeme başarısız</button></form>");
	}

	@PostMapping("/{reference}/success")
	ResponseEntity<Void> succeed(@PathVariable String reference) {
		return complete(reference, PaymentStatus.SUCCEEDED);
	}

	@PostMapping("/{reference}/failure")
	ResponseEntity<Void> fail(@PathVariable String reference) {
		return complete(reference, PaymentStatus.FAILED);
	}

	private ResponseEntity<Void> complete(String reference, PaymentStatus result) {
		find(reference);
		payments.complete(reference, result);
		return redirect("/fake-provider/" + reference);
	}

	private Payment find(String reference) {
		return payments.findByProviderReference(reference)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
	}

	private static ResponseEntity<Void> redirect(String url) {
		return ResponseEntity.status(HttpStatus.SEE_OTHER).location(URI.create(url)).build();
	}

	private static String page(String body) {
		return """
				<!DOCTYPE html><html lang="tr"><head><meta charset="utf-8"><title>Sahte ödeme</title></head>
				<body style="font-family:sans-serif;max-width:32rem;margin:3rem auto">
				<h1>Sahte ödeme sayfası</h1><p>Gerçek para çekilmez, kart bilgisi girilmez.</p>
				""" + body + "</body></html>";
	}

}
