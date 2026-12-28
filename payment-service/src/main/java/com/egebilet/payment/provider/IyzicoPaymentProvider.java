package com.egebilet.payment.provider;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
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

	private static final String INITIALIZE = "/payment/iyzipos/checkoutform/initialize/auth/ecom";

	// iyzico bu alanları zorunlu tutar. Sandbox için sabit, uydurma bilgidir; gerçek satışta kullanıcıdan alınmalıdır.
	private static final Map<String, String> TEST_ADDRESS = Map.of("contactName", "Test Alici", "city", "Izmir",
			"country", "Turkey", "address", "Test Mahallesi No 1");

	private final JsonMapper json = JsonMapper.shared();

	private final RestClient http;

	private final String apiKey;

	private final String secretKey;

	private final String returnUrl;

	IyzicoPaymentProvider(@Value("${payment.iyzico.base-url}") String baseUrl,
			@Value("${payment.iyzico.api-key}") String apiKey, @Value("${payment.iyzico.secret-key}") String secretKey,
			@Value("${payment.iyzico.return-url}") String returnUrl) {
		var requestFactory = new JdkClientHttpRequestFactory(
				HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
		requestFactory.setReadTimeout(Duration.ofSeconds(10));
		// iyzico, Accept-Encoding başlığı olan isteğe boş gövdeyle 200 döner.
		requestFactory.enableCompression(false);
		this.http = RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory).build();
		this.apiKey = apiKey;
		this.secretKey = secretKey;
		this.returnUrl = returnUrl;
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

	private static Map<String, String> testBuyer(Payment payment) {
		return Map.of("id", payment.getUserId().toString(), "name", "Test", "surname", "Alici", "email",
				"alici@example.com", "identityNumber", "11111111111", "registrationAddress", "Test Mahallesi No 1",
				"city", "Izmir", "country", "Turkey", "ip", "127.0.0.1");
	}

	private JsonNode post(String path, Object request) {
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
		JsonNode response = json.readTree(responseBody);
		if (!"success".equals(response.path("status").asString())) {
			throw new ProviderException("iyzico isteği reddetti: " + response.path("errorCode").asString() + " "
					+ response.path("errorMessage").asString());
		}
		return response;
	}

	private String authorization(String randomKey, String path, String body) {
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
			String signature = HexFormat.of()
				.formatHex(mac.doFinal((randomKey + path + body).getBytes(StandardCharsets.UTF_8)));
			String credentials = "apiKey:" + apiKey + "&randomKey:" + randomKey + "&signature:" + signature;
			return "IYZWSv2 " + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
		}
		catch (GeneralSecurityException ex) {
			throw new IllegalStateException(ex);
		}
	}

}
