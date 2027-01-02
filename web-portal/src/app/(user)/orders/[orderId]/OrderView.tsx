'use client';

import Link from 'next/link';
import { useRef, useState } from 'react';
import { api } from '../../../../api/endpoints';
import type { Order } from '../../../../api/types';
import { usePolling } from '../../../../api/usePolling';
import { Alert } from '../../../../components/Alert';
import { Button } from '../../../../components/Button';
import { Card } from '../../../../components/Card';
import { ErrorAlert } from '../../../../components/ErrorAlert';
import { formatPrice } from '../../../../format';
import { isFinal, isSlow, orderTitle, pollInterval, reasonText } from './orderRules';
import { PaymentBox } from './PaymentBox';

export function OrderView({ orderId }: { orderId: string }) {
  const [attempt, setAttempt] = useState(0);
  const [slow, setSlow] = useState(false);
  // 60 saniye, sorgunun başından değil o duruma girildiği andan sayılır.
  const since = useRef<{ status: Order['status']; at: number }>(undefined);

  const { data: order, error, loading } = usePolling(`order:${orderId}:${attempt}`, (signal) => api.getOrder(orderId, signal), {
    interval: ({ status }) => {
      if (since.current?.status !== status) since.current = { status, at: Date.now() };
      const elapsed = Date.now() - since.current.at;
      setSlow(isSlow(status, elapsed));
      return pollInterval(status, elapsed);
    },
  });

  const retry = () => {
    since.current = undefined;
    setSlow(false);
    setAttempt((n) => n + 1);
  };

  if (error?.status === 404) {
    return (
      <Card className="empty">
        <h1>Sipariş bulunamadı</h1>
        <p className="muted">Bu adreste bir siparişin yok.</p>
        <Link href="/" className="button button--secondary">Etkinliklere dön</Link>
      </Card>
    );
  }

  // 4xx sorguyu bitirir; ağ ve sunucu hatalarında sorgu kendiliğinden sürer.
  const stopped = !!error && error.status >= 400 && error.status < 500;

  return (
    <>
      <ErrorAlert error={error} />
      {stopped && <Button variant="secondary" className="self-start" onClick={retry}>Tekrar dene</Button>}
      {loading && (
        <Card narrow>
          <output className="visually-hidden">Sipariş yükleniyor…</output>
          <div className="skeleton skeleton--line" aria-hidden="true" />
          <div className="skeleton skeleton--line skeleton--short" aria-hidden="true" />
        </Card>
      )}
      {order && <OrderCard order={order} slow={slow} onRefresh={retry} />}
    </>
  );
}

function OrderCard({ order, slow, onRefresh }: { order: Order; slow: boolean; onRefresh: () => void }) {
  const { status, eventTitle, amount, currency } = order;
  const reason = reasonText(order);
  const failed = status === 'CANCELLED' || status === 'REFUND_PENDING' || status === 'REFUNDED';
  const working = status === 'PENDING' || status === 'PAID';

  return (
    <Card narrow className="order">
      <h1 aria-live="polite">{orderTitle(status)}</h1>
      {(eventTitle || amount !== null) && (
        <dl className="order__summary">
          {eventTitle && (
            <div>
              <dt className="muted">Etkinlik</dt>
              <dd>{eventTitle}</dd>
            </div>
          )}
          {amount !== null && (
            <div>
              <dt className="muted">Tutar</dt>
              <dd>{formatPrice(amount, currency ?? undefined)}</dd>
            </div>
          )}
        </dl>
      )}

      {failed && reason && <Alert tone="error">{reason}</Alert>}
      {working && !slow && <p className="muted">Bu sayfa kendiliğinden güncellenir.</p>}
      {working && slow && <Alert>İşlem sürüyor. Bu sayfayı sonra tekrar kontrol edebilirsin.</Alert>}
      {status === 'AWAITING_PAYMENT' && <PaymentBox orderId={order.orderId} expiresAt={order.expiresAt} />}
      {status === 'COMPLETED' && (
        <>
          <p className="muted">QR kodlu biletin e-posta adresine gönderiliyor.</p>
          <Link href="/tickets" className="button button--primary">Biletlerime git</Link>
        </>
      )}
      {status === 'REFUND_PENDING' && <p className="muted">Ücretin iade ediliyor. Bu sayfa kendiliğinden güncellenir.</p>}
      {/* Süre dolduktan sonra gelen ödeme siparişi iadeye çevirebilir; sorgu CANCELLED'da durduğu için elle yenilenir. */}
      {status === 'CANCELLED' && order.reason === 'RESERVATION_EXPIRED' && (
        <>
          <p className="muted">Ödeme yaptıysan ücretin iade edilir.</p>
          <Button variant="secondary" onClick={onRefresh}>Durumu yenile</Button>
        </>
      )}
      {isFinal(status) && status !== 'COMPLETED' && (
        <Link href="/" className="button button--secondary">Etkinliklere dön</Link>
      )}
    </Card>
  );
}
