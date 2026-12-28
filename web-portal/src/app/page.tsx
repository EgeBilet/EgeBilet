'use client';

import Link from 'next/link';
import { useState } from 'react';
import { api } from '../api/endpoints';
import { usePolling } from '../api/usePolling';
import { Button } from '../components/Button';
import { Card } from '../components/Card';
import { ErrorAlert } from '../components/ErrorAlert';
import { Poster } from '../components/Poster';
import { formatDateTime } from '../format';

export default function EventListPage() {
  // Anahtar değişince liste yeniden istenir (Yenile / Tekrar dene).
  const [attempt, setAttempt] = useState(0);
  const { data, error, loading } = usePolling(`events:${attempt}`, (signal) => api.listEvents(signal));
  const reload = () => setAttempt((n) => n + 1);

  return (
    <>
      <div className="hero">
        <Poster seed="" className="hero__art" />
        <h1>Ege’deki etkinlikleri keşfet</h1>
      </div>

      {error && (
        <>
          <ErrorAlert error={error} />
          <Button variant="secondary" className="self-start" onClick={reload}>Tekrar dene</Button>
        </>
      )}

      {loading && (
        <>
          <output className="visually-hidden">Etkinlikler yükleniyor…</output>
          <div className="event-grid" aria-hidden="true">
            {[1, 2, 3].map((n) => (
              <Card key={n} className="event-card">
                <div className="skeleton event-card__art" />
                <div className="event-card__body">
                  <div className="skeleton skeleton--line" />
                  <div className="skeleton skeleton--line skeleton--short" />
                </div>
              </Card>
            ))}
          </div>
        </>
      )}

      {data?.length === 0 && (
        <Card className="empty">
          <h2>Henüz etkinlik yok</h2>
          <p className="muted">Yeni etkinlikler eklendiğinde burada görünecek.</p>
          <Button variant="secondary" onClick={reload}>Yenile</Button>
        </Card>
      )}

      {!!data?.length && (
        <ul className="event-grid">
          {data.map((event) => (
            <li key={event.id}>
              <Card className="event-card">
                <Poster seed={event.id} className="event-card__art" />
                <div className="event-card__body">
                  <h2>{event.title}</h2>
                  <p className="muted">{formatDateTime(event.startsAt)} · {event.venue}</p>
                  <Link href={`/events/${event.id}`} className="button button--primary event-card__link" aria-label={`İncele: ${event.title}`}>
                    İncele
                  </Link>
                </div>
              </Card>
            </li>
          ))}
        </ul>
      )}
    </>
  );
}
