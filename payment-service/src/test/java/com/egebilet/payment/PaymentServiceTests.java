package com.egebilet.payment;

import java.time.Instant;
import java.util.UUID;

import com.egebilet.payment.payment.Payment;
import com.egebilet.payment.payment.PaymentRepository;
import com.egebilet.payment.payment.PaymentStatus;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("fake")
class PaymentServiceTests {

	private static final Instant EXPIRES_AT = Instant.now().plusSeconds(600);

	@Autowired
	PaymentRepository payments;

	@Autowired
	MockMvc mvc;

	@Test
	void odemeSiparisVeKullaniciIleKaydedilir() {
		UUID orderId = UUID.randomUUID();
		UUID userId = UUID.randomUUID();
		payments.saveAndFlush(new Payment(orderId, userId, 15050, "TRY", EXPIRES_AT));

		Payment saved = payments.findByOrderId(orderId).orElseThrow();
		assertThat(saved.getUserId()).isEqualTo(userId);
		assertThat(saved.getAmount()).isEqualTo(15050);
		assertThat(saved.getCurrency()).isEqualTo("TRY");
		assertThat(saved.getStatus()).isEqualTo(PaymentStatus.PENDING);
		assertThat(saved.getProviderReference()).isNull();
	}

	@Test
	void ayniSiparisIcinIkinciOdemeKaydedilemez() {
		UUID orderId = UUID.randomUUID();
		payments.saveAndFlush(new Payment(orderId, UUID.randomUUID(), 15050, "TRY", EXPIRES_AT));

		assertThatThrownBy(() -> payments.saveAndFlush(new Payment(orderId, UUID.randomUUID(), 15050, "TRY", EXPIRES_AT)))
			.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void saglikUcuAcikDigerleriKapali() throws Exception {
		mvc.perform(get("/actuator/health")).andExpect(status().isOk());
		mvc.perform(get("/api/v1/payments")).andExpect(status().isUnauthorized());
	}

}
