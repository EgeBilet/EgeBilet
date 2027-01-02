import { act, cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from '../api/errors';
import type { Order, OrderReason, OrderStatus, Role } from '../api/types';
import { OrderView } from '../app/(user)/orders/[orderId]/OrderView';
import { EventDetailView } from '../app/events/[eventId]/EventDetailView';
import { goToPayment } from '../payment/goToPayment';

const api = vi.hoisted(() => ({
  getOrder: vi.fn(), getPaymentSession: vi.fn(), createOrder: vi.fn(), getEvent: vi.fn(), listTicketTypes: vi.fn(),
}));
const router = vi.hoisted(() => ({ push: vi.fn() }));
const auth = vi.hoisted(() => ({ session: null as { role: Role } | null }));
vi.mock('../api/endpoints', () => ({ api }));
vi.mock('next/navigation', () => ({ useRouter: () => router }));
vi.mock('../auth/AuthContext', () => ({ useAuth: () => auth }));
vi.mock('../payment/goToPayment', () => ({ goToPayment: vi.fn() }));

const NOW = Date.parse('2027-01-02T10:00:00Z');
const order = (status: OrderStatus, reason: OrderReason | null = null): Order => ({
  orderId: 'o-1', status, reason, amount: 30100, currency: 'TRY', eventTitle: 'Kordon Caz Gecesi',
  expiresAt: new Date(NOW + 10 * 60_000).toISOString(),
});
const flush = (ms = 0) => act(() => vi.advanceTimersByTimeAsync(ms));
const button = (name: string) => screen.getByRole('button', { name }) as HTMLButtonElement;
const heading = () => screen.getByRole('heading', { level: 1 }).textContent;
const show = async () => {
  render(<OrderView orderId="o-1" />);
  await flush();
};

beforeEach(() => {
  vi.resetAllMocks();
  vi.useFakeTimers();
  vi.setSystemTime(NOW);
  auth.session = { role: 'USER' };
});
afterEach(() => {
  cleanup();
  vi.useRealTimers();
});

describe('sipariş sorgusu', () => {
  it.each(['COMPLETED', 'CANCELLED', 'REFUNDED'] as const)('%s durumunda sorgu durur', async (status) => {
    api.getOrder.mockResolvedValue(order(status));
    await show();
    await flush(60_000);
    expect(api.getOrder).toHaveBeenCalledTimes(1);
  });

  it('2 saniyede bir sorgular, 60 saniyeden sonra 10 saniyeye çıkar ve bilgi verir', async () => {
    api.getOrder.mockResolvedValue(order('PENDING'));
    await show();
    await flush(2000);
    expect(api.getOrder).toHaveBeenCalledTimes(2);
    expect(screen.queryByText(/İşlem sürüyor/)).toBeNull();
    await flush(58_000);
    expect(screen.getByText(/İşlem sürüyor/)).toBeTruthy();
    const calls = api.getOrder.mock.calls.length;
    await flush(9000);
    expect(api.getOrder).toHaveBeenCalledTimes(calls);
    await flush(1000);
    expect(api.getOrder).toHaveBeenCalledTimes(calls + 1);
  });

  it('60 saniye o duruma girildiği andan sayılır', async () => {
    api.getOrder.mockResolvedValue(order('AWAITING_PAYMENT'));
    await show();
    await flush(90_000);
    api.getOrder.mockResolvedValue(order('PAID'));
    await flush(2000);
    expect(heading()).toBe('Ödeme alındı, biletin hazırlanıyor');
    expect(screen.queryByText(/İşlem sürüyor/)).toBeNull();
  });

  it('sunucu hatasında eski durumu koruyup yeniden dener', async () => {
    api.getOrder
      .mockResolvedValueOnce(order('PENDING'))
      .mockRejectedValueOnce(new ApiError(503, 'SERVICE_UNAVAILABLE', 'Servis kapalı.'))
      .mockResolvedValue(order('COMPLETED'));
    await show();
    await flush(2000);
    expect(heading()).toBe('Biletlerin ayrılıyor');
    expect(screen.getByRole('alert').textContent).toContain('Servis kapalı.');
    await flush(2000);
    expect(heading()).toBe('Biletin hazır');
    expect(screen.queryByRole('alert')).toBeNull();
  });

  it('olmayan siparişi bildirir', async () => {
    api.getOrder.mockRejectedValue(new ApiError(404, 'ORDER_NOT_FOUND', 'x'));
    await show();
    expect(heading()).toBe('Sipariş bulunamadı');
  });
});

describe('sipariş sonucu', () => {
  it.each([
    ['CANCELLED', 'SOLD_OUT', 'Sipariş tamamlanamadı', 'Biletler tükendi'],
    ['CANCELLED', 'TICKET_TYPE_NOT_FOUND', 'Sipariş tamamlanamadı', 'Bilet türü bulunamadı'],
    ['CANCELLED', 'PAYMENT_FAILED', 'Sipariş tamamlanamadı', 'Ödeme alınamadı, tekrar deneyin'],
    ['CANCELLED', 'RESERVATION_EXPIRED', 'Sipariş tamamlanamadı', 'Ödeme süresi doldu'],
    ['CANCELLED', 'TIMEOUT', 'Sipariş tamamlanamadı', 'İşlem tamamlanamadı, tekrar deneyin'],
    ['REFUND_PENDING', 'TICKET_UNAVAILABLE', 'İade sürüyor', 'Bilet verilemedi, ücret iade ediliyor'],
    ['REFUNDED', 'TICKET_UNAVAILABLE', 'Ücret iade edildi', 'Bilet verilemedi'],
  ] as const)('%s %s', async (status, reason, title, text) => {
    api.getOrder.mockResolvedValue(order(status, reason));
    await show();
    expect(heading()).toBe(title);
    expect(screen.getByRole('alert').textContent).toBe(text);
  });

  it('süresi dolan siparişte elle yenileme iadeyi gösterir', async () => {
    api.getOrder
      .mockResolvedValueOnce(order('CANCELLED', 'RESERVATION_EXPIRED'))
      .mockResolvedValue(order('REFUND_PENDING', 'RESERVATION_EXPIRED'));
    await show();
    fireEvent.click(button('Durumu yenile'));
    await flush();
    expect(heading()).toBe('İade sürüyor');
  });
});

describe('ödeme', () => {
  beforeEach(() => {
    api.getOrder.mockResolvedValue(order('AWAITING_PAYMENT'));
    vi.mocked(goToPayment).mockReturnValue(true);
  });

  it('butona basılmadan oturum istemez; 404 gelirse yeniden deneyip yönlendirir', async () => {
    api.getPaymentSession
      .mockRejectedValueOnce(new ApiError(404, 'SESSION_NOT_FOUND', 'x'))
      .mockResolvedValue({ paymentUrl: 'https://odeme.test/1' });
    await show();
    expect(screen.getByText('10:00')).toBeTruthy();
    expect(api.getPaymentSession).not.toHaveBeenCalled();
    fireEvent.click(button('Ödemeye devam et'));
    expect(button('Ödeme sayfası açılıyor…').disabled).toBe(true);
    await flush(2000);
    expect(goToPayment).toHaveBeenCalledWith('https://odeme.test/1');
  });

  it('oturum hazır olmazsa dener, sonra butonu açar', async () => {
    api.getPaymentSession.mockRejectedValue(new ApiError(404, 'SESSION_NOT_FOUND', 'x'));
    await show();
    fireEvent.click(button('Ödemeye devam et'));
    await flush(20_000);
    expect(api.getPaymentSession).toHaveBeenCalledTimes(6);
    expect(screen.getByRole('alert').textContent).toContain('henüz hazır değil');
    expect(button('Ödemeye devam et').disabled).toBe(false);
  });

  it('süre sıfırlanınca butonu kapatır, sorgu sürer', async () => {
    await show();
    await flush(10 * 60_000);
    expect(button('Ödemeye devam et').disabled).toBe(true);
    const calls = api.getOrder.mock.calls.length;
    await flush(2000);
    expect(api.getOrder.mock.calls.length).toBeGreaterThan(calls);
  });
});

describe('satın al', () => {
  const press = async () => {
    fireEvent.click(button('Satın al'));
    await flush();
  };
  const open = async () => {
    api.getEvent.mockResolvedValue({ id: 'e-1', title: 'Caz', startsAt: '2027-01-15T17:00:00Z', venue: 'Kordon', description: '-' });
    api.listTicketTypes.mockResolvedValue([{ id: 't-1', name: 'Genel', price: 15050, currency: 'TRY', available: 5 }]);
    render(<EventDetailView eventId="e-1" />);
    await flush();
  };

  it('sipariş açar ve sipariş adresine gider; çift tıklama tek istek atar', async () => {
    api.createOrder.mockResolvedValue({ orderId: 'o-1', status: 'PENDING' });
    await open();
    const buy = button('Satın al');
    fireEvent.click(buy);
    fireEvent.click(buy);
    await flush();
    expect(api.createOrder).toHaveBeenCalledTimes(1);
    expect(api.createOrder.mock.calls[0][0]).toEqual({ ticketTypeId: 't-1', quantity: 1 });
    expect(router.push).toHaveBeenCalledWith('/orders/o-1');
  });

  it('tekrar denemede aynı anahtarı, adet değişince yenisini gönderir', async () => {
    api.createOrder.mockRejectedValue(new ApiError(0, 'NETWORK_ERROR', 'Ulaşılamadı.'));
    await open();
    await press();
    await press();
    fireEvent.change(screen.getByRole('spinbutton'), { target: { value: '2' } });
    await press();
    const keys = api.createOrder.mock.calls.map((call) => call[1]);
    expect(keys[0]).toBe(keys[1]);
    expect(keys[2]).not.toBe(keys[1]);
  });

  it('giriş yapılmamışsa girişe gönderir', async () => {
    auth.session = null;
    await open();
    await press();
    expect(router.push).toHaveBeenCalledWith('/login?from=%2Fevents%2Fe-1');
    expect(api.createOrder).not.toHaveBeenCalled();
  });

  it('organizatöre buton kapalıdır', async () => {
    auth.session = { role: 'ORGANIZER' };
    await open();
    expect(button('Satın al').disabled).toBe(true);
  });
});
