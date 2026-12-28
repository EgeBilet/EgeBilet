package com.egebilet.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.imageio.ImageIO;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** E-postayı gerçek Mailpit'ten okur ve içindeki QR görsellerini çözer. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class TicketMailTests {

	private final HttpClient http = HttpClient.newHttpClient();

	private final UUID orderId = UUID.randomUUID();

	@Autowired
	private NotificationService service;

	@Autowired
	private NotificationRepository notifications;

	@Autowired
	private JsonMapper json;

	@Autowired
	private Environment environment;

	@BeforeEach
	void clear() throws Exception {
		notifications.deleteAll();
		http.send(request("/api/v1/messages").DELETE().build(), BodyHandlers.discarding());
	}

	@Test
	void eachTicketHasItsOwnQrContainingOnlyTheCode() throws Exception {
		service.handle(UUID.randomUUID(), order("Kordon Caz Gecesi ğüşıöç", "EGE-1", "EGE-2"));

		JsonNode mail = onlyMail();
		assertThat(mail.get("Subject").asString()).isEqualTo("Biletlerin hazır: Kordon Caz Gecesi ğüşıöç");
		assertThat(mail.get("To").get(0).get("Address").asString()).isEqualTo("ayse@example.com");
		assertThat(mail.get("HTML").asString()).contains("cid:bilet-1", "cid:bilet-2", "Kordon Caz Gecesi ğüşıöç");
		assertThat(mail.get("Text").asString()).contains("EGE-1", "EGE-2");
		assertThat(qrContents(mail)).containsExactly("EGE-1", "EGE-2");
	}

	@Test
	void sentOrderIsNotMailedAgain() throws Exception {
		service.handle(UUID.randomUUID(), order("Kordon Caz Gecesi", "EGE-1"));
		service.handle(UUID.randomUUID(), order("Kordon Caz Gecesi", "EGE-1"));

		onlyMail();
	}

	@Test
	void eventTitleCannotInjectHtmlOrHeaders() throws Exception {
		service.handle(UUID.randomUUID(), order("<b>Caz</b>\r\nBcc: x@example.com", "EGE-1"));

		JsonNode mail = onlyMail();
		assertThat(mail.get("HTML").asString()).contains("&lt;b&gt;Caz&lt;/b&gt;").doesNotContain("<b>");
		assertThat(mail.get("Subject").asString()).isEqualTo("Biletlerin hazır: <b>Caz</b> Bcc: x@example.com");
		assertThat(mail.get("Bcc").isEmpty()).isTrue();
	}

	@Test
	void failedMailStaysPendingAndCanBeRetried() throws Exception {
		var unreachable = new JavaMailSenderImpl();
		unreachable.setHost("localhost");
		unreachable.setPort(1);
		var failing = new NotificationService(notifications, new TicketMailSender(unreachable, "bilet@egebilet.local"));
		OrderCompleted order = order("Kordon Caz Gecesi", "EGE-1");

		assertThatThrownBy(() -> failing.handle(UUID.randomUUID(), order)).isInstanceOf(MailException.class);
		assertThat(notifications.findByOrderId(orderId).orElseThrow().getStatus())
			.isEqualTo(NotificationStatus.PENDING);

		service.handle(UUID.randomUUID(), order);
		assertThat(notifications.findByOrderId(orderId).orElseThrow().getStatus()).isEqualTo(NotificationStatus.SENT);
		onlyMail();
	}

	private OrderCompleted order(String title, String... codes) {
		return new OrderCompleted(orderId, "ayse@example.com", title, List.of(codes));
	}

	private JsonNode onlyMail() throws Exception {
		JsonNode messages = json.readTree(get("/api/v1/messages")).get("messages");
		assertThat(messages.size()).isEqualTo(1);
		return json.readTree(get("/api/v1/message/" + messages.get(0).get("ID").asString()));
	}

	private List<String> qrContents(JsonNode mail) throws Exception {
		List<String> contents = new ArrayList<>();
		for (JsonNode image : mail.get("Inline")) {
			byte[] png = get("/api/v1/message/" + mail.get("ID").asString() + "/part/" + image.get("PartID").asString());
			var source = new BufferedImageLuminanceSource(ImageIO.read(new ByteArrayInputStream(png)));
			contents.add(new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(source))).getText());
		}
		return contents;
	}

	private byte[] get(String path) throws Exception {
		return http.send(request(path).build(), BodyHandlers.ofByteArray()).body();
	}

	private HttpRequest.Builder request(String path) {
		return HttpRequest.newBuilder(URI.create(environment.getRequiredProperty("test.mailpit.url") + path));
	}

}
