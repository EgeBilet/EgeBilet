'use client';

import Link from 'next/link';
import { api } from '../api/endpoints';
import { usePolling } from '../api/usePolling';
import { Card } from '../components/Card';
import { ErrorAlert } from '../components/ErrorAlert';
import { formatDateTime } from '../format';

// Geçici sade liste (API istemcisinin çalıştığını gösterir); tasarım WEB-04'te.
export default function EventListPage() {
  const { data, error, loading } = usePolling('events', (signal) => api.listEvents(signal));
  return (
    <>
      <h1>Ege’deki etkinlikleri keşfet</h1>
      <ErrorAlert error={error} />
      {loading && <p className="muted">Yükleniyor…</p>}
      {data?.length === 0 && <Card><p>Henüz etkinlik yok</p></Card>}
      {data?.map((event) => (
        <Card key={event.id}>
          <h2><Link href={`/events/${event.id}`}>{event.title}</Link></h2>
          <p className="muted">{formatDateTime(event.startsAt)} · {event.venue}</p>
        </Card>
      ))}
    </>
  );
}
