package com.egebilet.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class EventApiTests {

	private static final UUID ORGANIZER_ID = UUID.fromString("6f1c1a52-0000-4000-8000-000000000001");

	private static final String BODY = """
			{"title":"Yaz Konseri","startsAt":"2027-01-15T17:00:00Z","venue":"İzmir Arena","description":"Açık hava"}""";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private EventRepository events;

	@BeforeEach
	void clear() {
		events.deleteAll();
	}

	@Test
	void listIsPublicAndSortedByDate() throws Exception {
		save("Sonraki", "2027-03-01T17:00:00Z");
		save("Önceki", "2027-02-01T17:00:00Z");

		mvc.perform(get("/api/v1/events"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[*].title").value(contains("Önceki", "Sonraki")))
			.andExpect(jsonPath("$[0].startsAt").value("2027-02-01T17:00:00Z"))
			.andExpect(jsonPath("$[0].venue").value("İzmir Arena"))
			.andExpect(jsonPath("$[0].id").isNotEmpty())
			.andExpect(jsonPath("$[0].length()").value(4));
	}

	@Test
	void detailIsPublic() throws Exception {
		Event event = save("Yaz Konseri", "2027-01-15T17:00:00Z");

		mvc.perform(get("/api/v1/events/{id}", event.getId()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(event.getId().toString()))
			.andExpect(jsonPath("$.title").value("Yaz Konseri"))
			.andExpect(jsonPath("$.startsAt").value("2027-01-15T17:00:00Z"))
			.andExpect(jsonPath("$.venue").value("İzmir Arena"))
			.andExpect(jsonPath("$.description").value("Açık hava"))
			.andExpect(jsonPath("$.length()").value(5));
	}

	@ParameterizedTest
	@ValueSource(strings = { "00000000-0000-4000-8000-000000000000", "uuid-degil" })
	void unknownEventIs404(String id) throws Exception {
		expectError(mvc.perform(get("/api/v1/events/{id}", id)), 404, "EVENT_NOT_FOUND");
	}

	@Test
	void organizerCreatesEventAndOwnerComesFromToken() throws Exception {
		String withForeignOwner = BODY.replace("{\"title\"",
				"{\"organizerId\":\"00000000-0000-4000-8000-000000000000\",\"title\"");

		create(withForeignOwner, user("ORGANIZER")).andExpect(status().isCreated())
			.andExpect(jsonPath("$.id").isNotEmpty())
			.andExpect(jsonPath("$.length()").value(1));

		assertThat(events.findAll()).singleElement().satisfies(event -> {
			assertThat(event.getOrganizerId()).isEqualTo(ORGANIZER_ID);
			assertThat(event.getTitle()).isEqualTo("Yaz Konseri");
			assertThat(event.getStartsAt()).isEqualTo(Instant.parse("2027-01-15T17:00:00Z"));
			assertThat(event.getVenue()).isEqualTo("İzmir Arena");
			assertThat(event.getDescription()).isEqualTo("Açık hava");
		});
	}

	@Test
	void userCannotCreateEvent() throws Exception {
		expectError(create(BODY, user("USER")), 403, "FORBIDDEN");
		assertThat(events.count()).isZero();
	}

	@Test
	void missingOrBrokenTokenIs401() throws Exception {
		expectError(create(BODY, request -> request), 401, "UNAUTHORIZED");
		expectError(create(BODY, request -> {
			request.addHeader("Authorization", "Bearer bozuk.token.degeri");
			return request;
		}), 401, "UNAUTHORIZED");
		assertThat(events.count()).isZero();
	}

	@ParameterizedTest
	@ValueSource(strings = { "title", "startsAt", "venue", "description" })
	void missingFieldIs400(String field) throws Exception {
		String body = BODY.replace("\"" + field + "\"", "\"baska\"");

		expectError(create(body, user("ORGANIZER")), 400, "VALIDATION");
		assertThat(events.count()).isZero();
	}

	@Test
	void invalidValuesAre400() throws Exception {
		expectError(create(BODY.replace("Yaz Konseri", "  "), user("ORGANIZER")), 400, "VALIDATION");
		expectError(create(BODY.replace("Yaz Konseri", "a".repeat(256)), user("ORGANIZER")), 400, "VALIDATION");
		expectError(create(BODY.replace("2027-01-15T17:00:00Z", "yarın"), user("ORGANIZER")), 400, "VALIDATION");
		expectError(create("{bozuk", user("ORGANIZER")), 400, "VALIDATION");
		assertThat(events.count()).isZero();
	}

	@Test
	void openApiListsEndpoints() throws Exception {
		mvc.perform(get("/v3/api-docs"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.paths['/api/v1/events'].post").exists())
			.andExpect(jsonPath("$.paths['/api/v1/events/{id}'].get").exists());
	}

	private Event save(String title, String startsAt) {
		return events.save(new Event(ORGANIZER_ID, title, Instant.parse(startsAt), "İzmir Arena", "Açık hava"));
	}

	private ResultActions create(String body, RequestPostProcessor user) throws Exception {
		return mvc.perform(post("/api/v1/events").contentType(MediaType.APPLICATION_JSON).content(body).with(user));
	}

	private static RequestPostProcessor user(String role) {
		return jwt().jwt(token -> token.subject(ORGANIZER_ID.toString()))
			.authorities(new SimpleGrantedAuthority("ROLE_" + role));
	}

	private static void expectError(ResultActions result, int status, String code) throws Exception {
		result.andExpect(status().is(status))
			.andExpect(jsonPath("$.code").value(code))
			.andExpect(jsonPath("$.message").isNotEmpty())
			.andExpect(jsonPath("$.correlationId").isNotEmpty());
	}

}
