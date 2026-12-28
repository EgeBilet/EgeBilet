package com.egebilet.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.web.servlet.MockMvc;

/** Bağlamın açılması, migration'ın çalıştığını ve modelin tabloyla uyuştuğunu da doğrular. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class EventServiceApplicationTests {

	private static final Instant STARTS_AT = Instant.parse("2027-01-15T17:00:00Z");

	private static final UUID ORGANIZER_ID = UUID.fromString("6f1c1a52-0000-4000-8000-000000000001");

	@Autowired
	private EventRepository events;

	@Autowired
	private MockMvc mvc;

	@Test
	void healthIsUp() throws Exception {
		mvc.perform(get("/actuator/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
	}

	@Test
	void savesAndReadsEvent() {
		String description = "Açıklama ğüşıöç ".repeat(100);
		Event saved = events.save(new Event(ORGANIZER_ID, "Yaz Konseri", STARTS_AT, "İzmir Arena", description));

		Event found = events.findById(saved.getId()).orElseThrow();

		assertThat(found).isNotSameAs(saved);
		assertThat(found.getOrganizerId()).isEqualTo(ORGANIZER_ID);
		assertThat(found.getTitle()).isEqualTo("Yaz Konseri");
		assertThat(found.getStartsAt()).isEqualTo(STARTS_AT);
		assertThat(found.getVenue()).isEqualTo("İzmir Arena");
		assertThat(found.getDescription()).isEqualTo(description);
	}

	@Test
	void rejectsEventWithoutOrganizer() {
		Event event = new Event(null, "Yaz Konseri", STARTS_AT, "İzmir Arena", "Açıklama");

		assertThatThrownBy(() -> events.saveAndFlush(event)).isInstanceOf(DataIntegrityViolationException.class);
	}

}
