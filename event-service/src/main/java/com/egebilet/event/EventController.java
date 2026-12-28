package com.egebilet.event;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Etkinlik uçları. Kimin çağırabileceği {@link SecurityConfig} içindedir. */
@RestController
@RequestMapping("/api/v1/events")
class EventController {

	private final EventRepository events;

	private final EventPublisher publisher;

	EventController(EventRepository events, EventPublisher publisher) {
		this.events = events;
		this.publisher = publisher;
	}

	@GetMapping
	List<EventSummary> list() {
		return events.findAll(Sort.by("startsAt", "id"))
			.stream()
			.map(event -> new EventSummary(event.getId(), event.getTitle(), event.getStartsAt(), event.getVenue()))
			.toList();
	}

	@GetMapping("/{id}")
	EventDetail get(@PathVariable UUID id) {
		Event event = events.findById(id).orElseThrow(EventNotFoundException::new);
		return new EventDetail(event.getId(), event.getTitle(), event.getStartsAt(), event.getVenue(),
				event.getDescription());
	}

	/** Organizatör istekten değil, token'daki {@code sub} alanından alınır. */
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	CreateEventResponse create(@AuthenticationPrincipal Jwt user, @Valid @RequestBody CreateEventRequest request) {
		UUID organizerId = UUID.fromString(user.getSubject());
		Event event = events.save(new Event(organizerId, request.title(), request.startsAt(), request.venue(),
				request.description()));
		publisher.publish(event);
		return new CreateEventResponse(event.getId());
	}

	record EventSummary(UUID id, String title, Instant startsAt, String venue) {
	}

	record EventDetail(UUID id, String title, Instant startsAt, String venue, String description) {
	}

	record CreateEventRequest(
			@NotBlank(message = "Başlık zorunlu.") @Size(max = 255, message = "Başlık çok uzun.") String title,
			@NotNull(message = "Başlangıç tarihi zorunlu.") Instant startsAt,
			@NotBlank(message = "Mekân zorunlu.") @Size(max = 255, message = "Mekân çok uzun.") String venue,
			@NotBlank(message = "Açıklama zorunlu.") String description) {
	}

	record CreateEventResponse(UUID id) {
	}

}
