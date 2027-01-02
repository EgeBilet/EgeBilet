'use client';

import { useEffect, useRef, useState } from 'react';
import { api } from '../../../../api/endpoints';
import type { ApiError } from '../../../../api/errors';
import { poll } from '../../../../api/poll';
import { Alert } from '../../../../components/Alert';
import { Button } from '../../../../components/Button';
import { ErrorAlert } from '../../../../components/ErrorAlert';
import { goToPayment } from '../../../../payment/goToPayment';
import { formatRemaining } from './orderRules';

const RETRY_MS = 2000;
const MAX_RETRIES = 5;

/** Yalnızca AWAITING_PAYMENT iken gösterilir; durum değişince bekleyen oturum isteği de iptal olur. */
export function PaymentBox({ orderId, expiresAt }: { orderId: string; expiresAt: string | null }) {
  const [now, setNow] = useState(Date.now);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<ApiError | string | null>(null);
  const stop = useRef<() => void>(undefined);

  useEffect(() => {
    const timer = setInterval(() => setNow(Date.now()), 1000);
    // Sağlayıcıdan "geri" tuşuyla dönülürse sayfa eski haliyle gelir; buton kilitli kalmasın.
    const restore = (event: PageTransitionEvent) => {
      if (event.persisted) setBusy(false);
    };
    window.addEventListener('pageshow', restore);
    return () => {
      clearInterval(timer);
      window.removeEventListener('pageshow', restore);
      stop.current?.();
    };
  }, []);

  // Okunamayan tarihte geri sayım gösterilmez.
  const deadline = expiresAt ? Date.parse(expiresAt) : NaN;
  const remaining = Number.isNaN(deadline) ? null : deadline - now;
  // Sıfırlanınca web karar vermez: butonu kapatır, durum sunucudan değişene kadar sorgu sürer.
  const timeUp = remaining !== null && remaining <= 0;

  function pay() {
    let retries = 0;
    setBusy(true);
    setError(null);
    stop.current?.();
    stop.current = poll({
      fetcher: (signal) => api.getPaymentSession(orderId, signal),
      interval: () => null,
      errorIntervalMs: RETRY_MS,
      // 404: oturum henüz hazır değil.
      retryOnError: (e) => {
        const temporary = e.status === 404 || e.status === 0 || e.status >= 500;
        if (temporary && retries < MAX_RETRIES) {
          retries += 1;
          return true;
        }
        setError(e.status === 404 ? 'Ödeme sayfası henüz hazır değil. Birazdan tekrar dene.' : e);
        setBusy(false);
        return false;
      },
      onData: ({ paymentUrl }) => {
        if (goToPayment(paymentUrl)) return;
        setError('Ödeme adresi geçersiz.');
        setBusy(false);
      },
      onError: () => {},
    });
  }

  return (
    <>
      {remaining !== null && !timeUp && (
        <p className="order__remaining">
          <span className="muted">Kalan süre</span>
          <strong>{formatRemaining(remaining)}</strong>
        </p>
      )}
      {timeUp && <Alert>Ödeme süresi doldu, sipariş durumu kontrol ediliyor.</Alert>}
      {typeof error === 'string' ? <Alert tone="error">{error}</Alert> : <ErrorAlert error={error} />}
      <Button block busy={busy} disabled={timeUp} onClick={pay}>
        {busy ? 'Ödeme sayfası açılıyor…' : 'Ödemeye devam et'}
      </Button>
    </>
  );
}
