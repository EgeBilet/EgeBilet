'use client';

import { useRouter } from 'next/navigation';
import { useRef, useState } from 'react';
import { api } from '../../../api/endpoints';
import { usePolling } from '../../../api/usePolling';
import type { TicketType } from '../../../api/types';
import { useAuth } from '../../../auth/AuthContext';
import { loginPath } from '../../../auth/redirect';
import { Alert } from '../../../components/Alert';
import { Button } from '../../../components/Button';
import { Card } from '../../../components/Card';
import { ErrorAlert } from '../../../components/ErrorAlert';
import { Field } from '../../../components/Field';
import { formatPrice } from '../../../format';

const RETRY_MS = 3000;
/** İlk istekten sonra en çok bu kadar yeniden denenir. */
const MAX_RETRIES = 5;
const MAX_QUANTITY = 10;

export function TicketPanel({ eventId }: { eventId: string }) {
  const [attempt, setAttempt] = useState(0);
  const [gaveUp, setGaveUp] = useState(false);
  const failures = useRef(0);

  // 404: etkinlik Ticket'a henüz ulaşmadı; 0 ve 5xx: servis kapalı. İkisi de sınırlı sayıda yeniden denenir.
  const { data, error, loading } = usePolling(`ticket-types:${eventId}:${attempt}`, (signal) => api.listTicketTypes(eventId, signal), {
    interval: () => null,
    retryOnError: (e) => {
      const temporary = e.status === 404 || e.status === 0 || e.status >= 500;
      if (temporary && failures.current < MAX_RETRIES) {
        failures.current += 1;
        return true;
      }
      setGaveUp(true);
      return false;
    },
    errorIntervalMs: RETRY_MS,
  });

  const retry = () => {
    failures.current = 0;
    setGaveUp(false);
    setAttempt((n) => n + 1);
  };
  const preparing = error?.status === 404 && !gaveUp;

  return (
    <Card className="detail__tickets">
      <h2>Bilet seç</h2>
      {preparing && <Alert>Biletler hazırlanıyor. Birkaç saniye içinde yeniden denenecek.</Alert>}
      {error?.status === 404 && gaveUp && <Alert>Biletler henüz hazır değil.</Alert>}
      {error && error.status !== 404 && (
        <>
          <ErrorAlert error={error} />
          <p className="muted">Bilet bilgisi şu anda alınamıyor.</p>
        </>
      )}
      {gaveUp && <Button variant="secondary" onClick={retry}>Tekrar dene</Button>}
      {loading && <output className="visually-hidden">Biletler yükleniyor…</output>}
      {(loading || preparing) && (
        <>
          <div className="skeleton skeleton--ticket" aria-hidden="true" />
          <div className="skeleton skeleton--ticket" aria-hidden="true" />
        </>
      )}
      {data?.length === 0 && <p className="muted">Bu etkinlik için henüz bilet satışı açılmadı.</p>}
      {!!data?.length && <TicketSelection eventId={eventId} types={data} />}
    </Card>
  );
}

function TicketSelection({ eventId, types }: { eventId: string; types: TicketType[] }) {
  const inStock = types.filter((type) => type.available > 0);
  const [selectedId, setSelectedId] = useState(inStock[0]?.id);
  const [quantity, setQuantity] = useState('1');
  const selected = inStock.find((type) => type.id === selectedId);
  const soldOut = inStock.length === 0;

  const max = Math.min(MAX_QUANTITY, selected?.available ?? MAX_QUANTITY);
  const count = Number(quantity);
  const valid = Number.isInteger(count) && count >= 1 && count <= max;

  return (
    <>
      {soldOut && <Alert tone="error">Biletler tükendi</Alert>}
      <fieldset className="ticket-types">
        <legend className="visually-hidden">Bilet türü</legend>
        {types.map((type) => (
          <label key={type.id} className="ticket-type">
            <input
              type="radio"
              name="ticketType"
              value={type.id}
              checked={type.id === selectedId}
              disabled={type.available === 0}
              onChange={() => setSelectedId(type.id)}
            />
            <span className="ticket-type__name">
              <strong>{type.name}</strong>
              <span className="muted">{type.available === 0 ? 'Tükendi' : `${type.available} bilet kaldı`}</span>
            </span>
            <strong>{formatPrice(type.price, type.currency)}</strong>
          </label>
        ))}
      </fieldset>
      {selected && (
        <>
          <Field
            label={`Adet (1–${max})`}
            type="number"
            inputMode="numeric"
            min={1}
            max={max}
            value={quantity}
            onChange={(event) => setQuantity(event.target.value)}
            error={valid ? undefined : `1 ile ${max} arasında bir sayı yaz.`}
          />
          <p className="ticket-total">
            <span className="muted">Toplam</span>
            <strong>{valid ? formatPrice(selected.price * count, selected.currency) : '-'}</strong>
          </p>
        </>
      )}
      {soldOut ? (
        <Button block disabled>Tükendi</Button>
      ) : (
        <BuyButton eventId={eventId} ticketTypeId={selected?.id} quantity={count} valid={valid} />
      )}
    </>
  );
}

function BuyButton({ eventId, ticketTypeId, quantity, valid }: { eventId: string; ticketTypeId?: string; quantity: number; valid: boolean }) {
  const { session } = useAuth();
  const router = useRouter();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<unknown>(null);
  // Aynı seçim yeniden denenirse aynı anahtar gider; sunucu ikinci sipariş açmaz.
  const attempt = useRef<{ selection: string; key: string }>(undefined);
  const organizer = session?.role === 'ORGANIZER';

  async function buy() {
    if (!ticketTypeId) return;
    if (!session) {
      router.push(loginPath(`/events/${eventId}`));
      return;
    }
    const selection = `${ticketTypeId}:${quantity}`;
    if (attempt.current?.selection !== selection) attempt.current = { selection, key: crypto.randomUUID() };
    setBusy(true);
    setError(null);
    try {
      const { orderId } = await api.createOrder({ ticketTypeId, quantity }, attempt.current.key);
      attempt.current = undefined;
      router.push(`/orders/${orderId}`);
    } catch (e) {
      setError(e);
      setBusy(false);
    }
  }

  return (
    <>
      <ErrorAlert error={error} />
      <Button block busy={busy} disabled={session === undefined || organizer || !ticketTypeId || !valid} onClick={buy}>
        {busy ? 'Sipariş oluşturuluyor…' : 'Satın al'}
      </Button>
      {organizer && <p className="muted ticket-note">Organizatör hesabıyla bilet alınamaz.</p>}
      {session === null && <p className="muted ticket-note">Satın almak için giriş yapman istenecek.</p>}
    </>
  );
}
