package com.egebilet.notification;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.qrcode.QRCodeWriter;

/** Bilet kodunu QR görseline çevirir. Kodu üretmez, içine başka bilgi eklemez. */
final class QrCode {

	private static final int SIZE = 240;

	private QrCode() {
	}

	static byte[] png(String ticketCode) {
		try {
			var matrix = new QRCodeWriter().encode(ticketCode, BarcodeFormat.QR_CODE, SIZE, SIZE,
					Map.of(EncodeHintType.CHARACTER_SET, "UTF-8"));
			var out = new ByteArrayOutputStream();
			MatrixToImageWriter.writeToStream(matrix, "PNG", out);
			return out.toByteArray();
		}
		catch (WriterException ex) {
			throw new IllegalArgumentException("Bilet kodu QR'a çevrilemedi", ex);
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}

}
