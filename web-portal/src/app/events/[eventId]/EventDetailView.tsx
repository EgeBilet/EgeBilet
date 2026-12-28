'use client';

import Link from 'next/link';
import { useState } from 'react';
import { api } from '../../../api/endpoints';
import { usePolling } from '../../../api/usePolling';
import { Button } from '../../../components/Button';
import { Card } from '../../../components/Card';
import { ErrorAlert } from '../../../components/ErrorAlert';
import { Poster } from '../../../components/Poster';
import { formatDateTime } from '../../../format';
import { TicketPanel } from './TicketPanel';

export function EventDetailView({ eventId }: { eventId: string }) {
  const [attempt, setAttempt] = useState(0);
  const { data: event, error, loading } = usePolling(`event:${eventId}:${attempt}`, (signal) => api.getEvent(eventId, signal));

  if (error?.status === 404) {
    return (
      <Card className="empty">
        <h1>Etkinlik bulunamadı</h1>
        <p className="muted">Bu adreste bir etkinlik yok.</p>
        <Link href="/" className="button button--secondary">Etkinliklere dön</Link>
      </Card>
    );
  }

  return (
    <>
      {error && (
        <>
          <ErrorAlert error={error} />
          <Button variant="secondary" className="self-start" onClick={() => setAttempt((n) => n + 1)}>Tekrar dene</Button>
        </>
      )}
      {loading && (
        <>
          <output className="visually-hidden">Etkinlik yükleniyor…</output>
          <div className="skeleton detail__art" aria-hidden="true" />
          <div className="skeleton skeleton--line skeleton--short" aria-hidden="true" />
        </>
      )}
      {event && (
        <>
          <Poster seed={event.id} className="detail__art" />
          <div className="detail">
            <div className="detail__info">
              <h1>{event.title}</h1>
              <ul className="chips">
                <li>{formatDateTime(event.startsAt)}</li>
                <li>{event.venue}</li>
              </ul>
              <Card>
                <h2>Etkinlik hakkında</h2>
                <p className="muted detail__description">{event.description}</p>
              </Card>
            </div>
            {/* Ayrı bileşen: ticket-service kapalı olsa da etkinlik bilgisi görünür. */}
            <TicketPanel key={event.id} eventId={event.id} />
          </div>
        </>
      )}
    </>
  );
}
