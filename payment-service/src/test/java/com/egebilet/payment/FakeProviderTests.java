package com.egebilet.payment;

import java.util.UUID;

import com.egebilet.payment.payment.PaymentRepository;
import com.egebilet.payment.payment.PaymentService;
import com.egebilet.payment.payment.PaymentStatus;
import com.egebilet.payment.provider.PaymentProvider;
import com.egebilet.payment.provider.ProviderSession;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.ClassPathBeanDefinitionScanner;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("fake")
class FakeProviderTests {

	@Autowired
	PaymentService service;

	@Autowired
	PaymentRepository payments;

	@Autowired
	MockMvc mvc;

	@Test
	void odemeSayfasindanBasariliOdemeYapilir() throws Exception {
		UUID orderId = UUID.randomUUID();
		String page = open(orderId);

		mvc.perform(get(page)).andExpect(status().isOk()).andExpect(content().string(containsString("150.50 TRY")));
		mvc.perform(post(page + "/success")).andExpect(status().isSeeOther());

		assertThat(statusOf(orderId)).isEqualTo(PaymentStatus.SUCCEEDED);
	}

	@Test
	void odemeSayfasindanBasarisizOdemeYapilir() throws Exception {
		UUID orderId = UUID.randomUUID();
		mvc.perform(post(open(orderId) + "/failure")).andExpect(status().isSeeOther());

		assertThat(statusOf(orderId)).isEqualTo(PaymentStatus.FAILED);
	}

	@Test
	void sonuclananOdemeDegismez() throws Exception {
		UUID orderId = UUID.randomUUID();
		String page = open(orderId);
		mvc.perform(post(page + "/success"));
		mvc.perform(post(page + "/failure"));

		assertThat(statusOf(orderId)).isEqualTo(PaymentStatus.SUCCEEDED);
	}

	@Test
	void ayniSiparisIcinIkinciOturumAcilmaz() {
		UUID orderId = UUID.randomUUID();
		open(orderId);

		assertThatThrownBy(() -> open(orderId)).isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void bilinmeyenOturum404Doner() throws Exception {
		mvc.perform(get("/fake-provider/yok")).andExpect(status().isNotFound());
		mvc.perform(post("/fake-provider/yok/success")).andExpect(status().isNotFound());
	}

	@Test
	void profilVerilmezseSahteSaglayiciYuklenmez() {
		ApplicationContextRunner runner = new ApplicationContextRunner().withInitializer(
				context -> new ClassPathBeanDefinitionScanner(
						(BeanDefinitionRegistry) context, true,
						context.getEnvironment())
					.scan("com.egebilet.payment.provider"));

		runner.run(context -> assertThat(context).hasNotFailed().doesNotHaveBean(PaymentProvider.class));
	}

	private String open(UUID orderId) {
		ProviderSession session = service.start(orderId, UUID.randomUUID(), 15050, "TRY");
		return session.paymentUrl().replace("http://localhost:8085", "");
	}

	private PaymentStatus statusOf(UUID orderId) {
		return payments.findByOrderId(orderId).orElseThrow().getStatus();
	}

}
