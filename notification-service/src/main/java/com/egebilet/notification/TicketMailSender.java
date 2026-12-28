package com.egebilet.notification;

import java.util.List;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

/** Sipariş sahibine her bilet için ayrı QR içeren e-postayı gönderir. */
@Component
class TicketMailSender {

	private final JavaMailSender mail;

	private final String from;

	TicketMailSender(JavaMailSender mail, @Value("${notification.mail.from}") String from) {
		this.mail = mail;
		this.from = from;
	}

	void send(OrderCompleted order) {
		// Konu tek satır olmalı; başlıktaki satır sonları boşluğa çevrilir.
		String title = order.eventTitle().strip().replaceAll("\\s+", " ");
		List<String> codes = order.ticketCodes();
		try {
			MimeMessage message = mail.createMimeMessage();
			var helper = new MimeMessageHelper(message, true, "UTF-8");
			helper.setFrom(from);
			helper.setTo(order.email());
			helper.setSubject("Biletlerin hazır: " + title);
			helper.setText(text(title, codes), html(title, codes));
			// Görseller metinden sonra eklenmeli; HTML onlara "cid:bilet-1" ile bağlanır.
			for (int i = 0; i < codes.size(); i++) {
				helper.addInline("bilet-" + (i + 1), new ByteArrayResource(QrCode.png(codes.get(i))), "image/png");
			}
			mail.send(message);
		}
		catch (MessagingException ex) {
			throw new MailPreparationException("E-posta hazırlanamadı", ex);
		}
	}

	private static String text(String title, List<String> codes) {
		return "Biletlerin hazır\n\nEtkinlik: " + title + "\nBilet kodları:\n- " + String.join("\n- ", codes)
				+ "\n\nGirişte QR kodunu veya bilet kodunu göster.\n";
	}

	private static String html(String title, List<String> codes) {
		var tickets = new StringBuilder();
		for (int i = 0; i < codes.size(); i++) {
			tickets.append("""
					<div style="border:1px solid #d9dee5;border-radius:8px;padding:16px;margin:16px 0;text-align:center">
					<p style="margin:0 0 8px">Bilet %d / %d</p>
					<img src="cid:bilet-%d" width="240" height="240" alt="Bilet QR kodu">
					<p style="margin:8px 0 0;font-family:monospace;font-size:16px">%s</p>
					</div>
					""".formatted(i + 1, codes.size(), i + 1, HtmlUtils.htmlEscape(codes.get(i), "UTF-8")));
		}
		return """
				<!DOCTYPE html>
				<html lang="tr">
				<body style="font-family:Arial,sans-serif;color:#1d2733;max-width:480px;margin:0 auto;padding:24px">
				<h1 style="font-size:22px">Biletlerin hazır</h1>
				<p>Etkinlik: <strong>%s</strong></p>
				%s<p>Girişte her bilet için kendi QR kodunu göster.</p>
				</body>
				</html>
				""".formatted(HtmlUtils.htmlEscape(title, "UTF-8"), tickets);
	}

}
