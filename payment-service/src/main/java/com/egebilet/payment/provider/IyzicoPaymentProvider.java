package com.egebilet.payment.provider;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import com.egebilet.payment.payment.Payment;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** iyzico ödeme formu (sandbox). Kart bilgisi yalnızca iyzico'nun sayfasında girilir. */
@Component
@Profile("iyzico")
class IyzicoPaymentProvider implements PaymentProvider {

	private static final String DETAIL = "/payment/iyzipos/checkoutform/auth/ecom/detail";

	private static final String INITIALIZE = "/payment/iyzipos/checkoutform/initialize/auth/ecom";

	// iyzico bu alanları zorunlu tutar. Sandbox için sabit, uydurma bilgidir; gerçek satışta kullanıcıdan alınmalıdır.
	private static final Map<String, String> TEST_ADDRESS = Map.of("contactName", "Test Alici", "city", "Izmir",
			"country", "Turkey", "address", "Test Mahallesi No 1");

	private final JsonMapper json = JsonMapper.shared();

	private final RestClient http;

	private final String apiKey;

	private final String secretKey;

	private final String returnUrl;

	private final boolean signatureRequired;

	IyzicoPaymentProvider(@Value("${payment.iyzico.base-url}") String baseUrl,
			@Value("${payment.iyzico.api-key}") String apiKey, @Value("${payment.iyzico.secret-key}") String secretKey,
			@Value("${payment.iyzico.return-url}") String returnUrl,
			@Value("${payment.iyzico.signature-required}") boolean signatureRequired) {
		var requestFactory = new JdkClientHttpRequestFactory(
				HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
		requestFactory.setReadTimeout(Duration.ofSeconds(10));
		// iyzico, Accept-Encoding başlığı olan isteğe boş gövdeyle 200 döner.
		requestFactory.enableCompression(false);
		this.http = RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory).build();
		this.apiKey = apiKey;
		this.secretKey = secretKey;
		this.returnUrl = returnUrl;
		this.signatureRequired = signatureRequired;
	}

	@Override
	public ProviderSession openSession(Payment payment) {
		String orderId = payment.getOrderId().toString();
		// Kuruştan liraya dönüşüm yalnızca burada: 15050 -> "150.50"
		String price = BigDecimal.valueOf(payment.getAmount(), 2).toPlainString();
		Map<String, Object> request = Map.ofEntries(Map.entry("locale", "tr"), Map.entry("conversationId", orderId),
				Map.entry("basketId", orderId), Map.entry("price", price), Map.entry("paidPrice", price),
				Map.entry("currency", payment.getCurrency()), Map.entry("paymentGroup", "PRODUCT"),
				Map.entry("callbackUrl", returnUrl + orderId), Map.entry("enabledInstallments", List.of(1)),
				Map.entry("buyer", testBuyer(payment)), Map.entry("billingAddress", TEST_ADDRESS),
				Map.entry("basketItems", List.of(Map.of("id", orderId, "name", "Etkinlik bileti", "category1",
						"Etkinlik", "itemType", "VIRTUAL", "price", price))));
		JsonNode response = post(INITIALIZE, request);
		return new ProviderSession(response.path("token").asString(), response.path("paymentPageUrl").asString());
	}

	/** Oturumdaki ödeme alındıysa iyzico'daki ödeme kimliğini döner. */
	Optional<String> findSuccessfulPayment(String token) {
		JsonNode result = send(DETAIL, Map.of("locale", "tr", "token", token));
		boolean paid = "success".equals(result.path("status").asString())
				&& "SUCCESS".equals(result.path("paymentStatus").asString())
				// 1: onaylandı. 0 incelemede demektir; henüz ödeme sayılmaz.
				&& result.path("fraudStatus").asInt(0) == 1;
		return paid ? Optional.of(result.path("paymentId").asString()) : Optional.empty();
	}

	/**
	 * Bildirimin imzasını doğrular. iyzico imzayı istek üzerine açar; açılana kadar signature-required=false ile
	 * imzasız bildirim kabul edilir, yanlış imza her zaman reddedilir.
	 */
	boolean isAuthentic(JsonNode notification, String signature) {
		if (signature == null) {
			return !signatureRequired;
		}
		StringBuilder signed = new StringBuilder(secretKey);
		for (String field : List.of("iyziEventType", "iyziPaymentId", "token", "paymentConversationId", "status")) {
			signed.append(notification.path(field).asString(""));
		}
		return MessageDigest.isEqual(hmac(signed.toString()).getBytes(StandardCharsets.UTF_8),
				signature.getBytes(StandardCharsets.UTF_8));
	}

	private static Map<String, String> testBuyer(Payment payment) {
		return Map.of("id", payment.getUserId().toString(), "name", "Test", "surname", "Alici", "email",
				"alici@example.com", "identityNumber", "11111111111", "registrationAddress", "Test Mahallesi No 1",
				"city", "Izmir", "country", "Turkey", "ip", "127.0.0.1");
	}

	private JsonNode post(String path, Object request) {
		JsonNode response = send(path, request);
		if (!"success".equals(response.path("status").asString())) {
			throw new ProviderException("iyzico isteği reddetti: " + response.path("errorCode").asString() + " "
					+ response.path("errorMessage").asString());
		}
		return response;
	}

	private JsonNode send(String path, Object request) {
		// İmza gövdenin tam haliyle hesaplanır; bu yüzden metin olarak gönderilir.
		String body = json.writeValueAsString(request);
		String randomKey = UUID.randomUUID().toString();
		String responseBody = http.post()
			.uri(path)
			.contentType(MediaType.APPLICATION_JSON)
			.accept(MediaType.APPLICATION_JSON)
			.header(HttpHeaders.AUTHORIZATION, authorization(randomKey, path, body))
			.header("x-iyzi-rnd", randomKey)
			.body(body.getBytes(StandardCharsets.UTF_8))
			.retrieve()
			.body(String.class);
		if (responseBody == null) {
			throw new ProviderException("iyzico boş cevap döndü");
		}
		return json.readTree(responseBody);
	}

	private String authorization(String randomKey, String path, String body) {
		String credentials = "apiKey:" + apiKey + "&randomKey:" + randomKey + "&signature:"
				+ hmac(randomKey + path + body);
		return "IYZWSv2 " + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
	}

	private String hmac(String value) {
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
			return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
		}
		catch (GeneralSecurityException ex) {
			throw new IllegalStateException(ex);
		}
	}

}
