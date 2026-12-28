package com.egebilet.event;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Etkinlik. Güncelleme kapsam dışı olduğu için setter yoktur; fiyat ve stok Ticket servisindedir. */
@Entity
@Table(name = "events")
public class Event {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	/** Token'daki {@code sub} değeri. */
	@Column(nullable = false, updatable = false)
	private UUID organizerId;

	@Column(nullable = false)
	private String title;

	@Column(nullable = false)
	private Instant startsAt;

	@Column(nullable = false)
	private String venue;

	@Column(nullable = false)
	private String description;

	protected Event() {
		// JPA için
	}

	public Event(UUID organizerId, String title, Instant startsAt, String venue, String description) {
		this.organizerId = organizerId;
		this.title = title;
		this.startsAt = startsAt;
		this.venue = venue;
		this.description = description;
	}

	public UUID getId() {
		return id;
	}

	public UUID getOrganizerId() {
		return organizerId;
	}

	public String getTitle() {
		return title;
	}

	public Instant getStartsAt() {
		return startsAt;
	}

	public String getVenue() {
		return venue;
	}

	public String getDescription() {
		return description;
	}

}
