'use client';

import Link from 'next/link';
import { useState } from 'react';
import { api } from '../api/endpoints';
import { usePolling } from '../api/usePolling';
import { Button } from '../components/Button';
import { Card } from '../components/Card';
import { ErrorAlert } from '../components/ErrorAlert';
import { Field } from '../components/Field';
import { Poster } from '../components/Poster';
import { dateBadge, formatDateTime } from '../format';
import { filterEvents, PERIODS, type Period } from './filterEvents';

export default function EventListPage() {
  // Anahtar değişince liste yeniden istenir (Yenile / Tekrar dene).
  const [attempt, setAttempt] = useState(0);
  const { data, error, loading } = usePolling(`events:${attempt}`, (signal) => api.listEvents(signal));
  const reload = () => setAttempt((n) => n + 1);
  const [query, setQuery] = useState('');
  const [period, setPeriod] = useState<Period>('all');
  const visible = filterEvents(data ?? [], query, period);
  const clearFilters = () => {
    setQuery('');
    setPeriod('all');
  };

  return (
    <>
      <div className="hero">
        <Poster seed="" className="hero__art" />
        <h1>Ege’deki etkinlikleri keşfet</h1>
        <div className="hero__search">
          <Field label="Etkinlik veya mekân ara" type="search" value={query} onChange={(e) => setQuery(e.target.value)} />
        </div>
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
        <fieldset className="filters">
          <legend className="visually-hidden">Tarihe göre filtrele</legend>
          {PERIODS.map(({ value, label }) => (
            <button key={value} type="button" className="filter" aria-pressed={period === value} onClick={() => setPeriod(value)}>
              {label}
            </button>
          ))}
        </fieldset>
      )}

      {!!data?.length && visible.length === 0 && (
        <Card className="empty">
          <h2>Uygun etkinlik bulunamadı</h2>
          <p className="muted">Aramayı veya tarih filtresini değiştirmeyi dene.</p>
          <Button variant="secondary" onClick={clearFilters}>Filtreleri temizle</Button>
        </Card>
      )}

      {visible.length > 0 && (
        <ul className="event-grid">
          {visible.map((event) => (
            <li key={event.id}>
              <Card className="event-card">
                <div className="event-card__media">
                  <Poster seed={event.id} className="event-card__art" />
                  <DateBadge iso={event.startsAt} />
                </div>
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

/** Tarih kartta yazıyla da geçtiği için rozet ekran okuyuculardan gizlenir. */
function DateBadge({ iso }: { iso: string }) {
  const badge = dateBadge(iso);
  if (!badge) return null;
  return (
    <span className="date-badge" aria-hidden="true">
      <strong>{badge.day}</strong>
      {badge.month}
    </span>
  );
}
