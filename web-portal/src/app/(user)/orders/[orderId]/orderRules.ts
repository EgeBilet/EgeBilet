// docs/mimari-akis.md "Sipariş durum tablosu", "Sipariş nedeni" ve "Web akışında dayanıklılık" kuralları.
import type { Order, OrderReason, OrderStatus } from '../../../../api/types';

const POLL_MS = 2000;
const SLOW_POLL_MS = 10_000;
const SLOW_AFTER_MS = 60_000;

const FINAL: OrderStatus[] = ['COMPLETED', 'CANCELLED', 'REFUNDED'];
export const isFinal = (status: OrderStatus) => FINAL.includes(status);

/** PENDING veya PAID, o durumda 60 saniyeyi aştı mı? */
export const isSlow = (status: OrderStatus, msInStatus: number) =>
  (status === 'PENDING' || status === 'PAID') && msInStatus >= SLOW_AFTER_MS;

/** Sonraki sorguya kadar beklenecek süre; null sorguyu bitirir. */
export const pollInterval = (status: OrderStatus, msInStatus: number) => {
  if (isFinal(status)) return null;
  return isSlow(status, msInStatus) ? SLOW_POLL_MS : POLL_MS;
};

const TITLES: Record<OrderStatus, string> = {
  PENDING: 'Biletlerin ayrılıyor',
  AWAITING_PAYMENT: 'Ödeme bekleniyor',
  PAID: 'Ödeme alındı, biletin hazırlanıyor',
  COMPLETED: 'Biletin hazır',
  CANCELLED: 'Sipariş tamamlanamadı',
  REFUND_PENDING: 'İade sürüyor',
  REFUNDED: 'Ücret iade edildi',
};

const REASONS: Record<OrderReason, string> = {
  SOLD_OUT: 'Biletler tükendi',
  TICKET_TYPE_NOT_FOUND: 'Bilet türü bulunamadı',
  PAYMENT_FAILED: 'Ödeme alınamadı, tekrar deneyin',
  RESERVATION_EXPIRED: 'Ödeme süresi doldu',
  TIMEOUT: 'İşlem tamamlanamadı, tekrar deneyin',
  TICKET_UNAVAILABLE: 'Bilet verilemedi, ücret iade ediliyor',
};

export const orderTitle = (status: OrderStatus) => TITLES[status] ?? 'Sipariş durumu';

export function reasonText({ status, reason }: Pick<Order, 'status' | 'reason'>) {
  if (!reason) return null;
  // İade bittikten sonra "iade ediliyor" denmez.
  if (status === 'REFUNDED' && reason === 'TICKET_UNAVAILABLE') return 'Bilet verilemedi';
  return REASONS[reason] ?? null;
}

/** Kalan süre "9:05" biçiminde. */
export const formatRemaining = (ms: number) => {
  const seconds = Math.max(0, Math.ceil(ms / 1000));
  return `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, '0')}`;
};
