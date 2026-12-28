import { act, cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import type { TicketType } from '../api/types';
import { ApiError } from '../api/errors';
import { EventDetailView } from '../app/events/[eventId]/EventDetailView';
import EventListPage from '../app/page';

const api = vi.hoisted(() => ({ listEvents: vi.fn(), getEvent: vi.fn(), listTicketTypes: vi.fn() }));
vi.mock('../api/endpoints', () => ({ api }));

const event = { id: 'e-1', title: 'Kordon Caz Gecesi', startsAt: '2027-01-15T17:00:00Z', venue: 'Kordon', description: 'Açık hava.' };
const type = (id: string, available: number, price = 15050): TicketType => ({ id, name: `Tür ${id}`, price, currency: 'TRY', available });
const buyButton = (name = 'Satın al') => screen.getByRole('button', { name }) as HTMLButtonElement;
const flush = (ms = 0) => act(() => vi.advanceTimersByTimeAsync(ms));

beforeEach(() => {
  vi.resetAllMocks();
  vi.useFakeTimers();
  api.getEvent.mockResolvedValue(event);
});
afterEach(() => {
  cleanup();
  vi.useRealTimers();
});

describe('etkinlik listesi', () => {
  it('yüklenirken bilgi verir, sonra etkinliği detay bağlantısıyla gösterir', async () => {
    api.listEvents.mockResolvedValue([event]);
    render(<EventListPage />);
    expect(screen.getByRole('status').textContent).toContain('yükleniyor');
    await flush();
    expect(screen.getByRole('link', { name: `İncele: ${event.title}` }).getAttribute('href')).toBe('/events/e-1');
  });

  it('boşsa bilgi verir, Yenile yeniden ister', async () => {
    api.listEvents.mockResolvedValueOnce([]).mockResolvedValueOnce([event]);
    render(<EventListPage />);
    await flush();
    expect(screen.getByText('Henüz etkinlik yok')).toBeTruthy();
    fireEvent.click(screen.getByRole('button', { name: 'Yenile' }));
    await flush();
    expect(screen.getByText(event.title)).toBeTruthy();
  });
});

describe('etkinlik detayı', () => {
  it('seçilen türe ve adede göre toplamı hesaplar; geçersiz adedi belirtir', async () => {
    api.listTicketTypes.mockResolvedValue([type('a', 0), type('b', 42), type('c', 3, 32000)]);
    render(<EventDetailView eventId="e-1" />);
    await flush();
    const radios = screen.getAllByRole('radio') as HTMLInputElement[];
    expect(radios.map((r) => [r.disabled, r.checked])).toEqual([[true, false], [false, true], [false, false]]);

    const input = () => screen.getByRole('spinbutton') as HTMLInputElement;
    fireEvent.change(input(), { target: { value: '2' } });
    expect(screen.getByText('Toplam').parentElement!.textContent).toContain('301,00');

    fireEvent.click(radios[2]);
    fireEvent.change(input(), { target: { value: '4' } });
    expect(screen.getByText('1 ile 3 arasında bir sayı yaz.')).toBeTruthy();
    expect(buyButton().disabled).toBe(true);
  });

  it('tüm türler bittiyse tükendi gösterir', async () => {
    api.listTicketTypes.mockResolvedValue([type('a', 0)]);
    render(<EventDetailView eventId="e-1" />);
    await flush();
    expect(screen.getByRole('alert').textContent).toBe('Biletler tükendi');
    expect(buyButton('Tükendi').disabled).toBe(true);
    expect(screen.queryByRole('spinbutton')).toBeNull();
  });

  it('bilet türleri 404 iken "hazırlanıyor" der ve yeniden dener', async () => {
    api.listTicketTypes
      .mockRejectedValueOnce(new ApiError(404, 'EVENT_NOT_FOUND', 'x'))
      .mockResolvedValueOnce([type('a', 5)]);
    render(<EventDetailView eventId="e-1" />);
    await flush();
    expect(screen.getByText(/Biletler hazırlanıyor/)).toBeTruthy();
    await flush(3000);
    expect(screen.getByText('5 bilet kaldı')).toBeTruthy();
    expect(screen.queryByText(/Biletler hazırlanıyor/)).toBeNull();
  });

  it('ticket kapalıyken etkinlik bilgisi yine görünür', async () => {
    api.listTicketTypes.mockRejectedValue(new ApiError(503, 'SERVICE_UNAVAILABLE', 'Servis kapalı.'));
    render(<EventDetailView eventId="e-1" />);
    await flush();
    expect(screen.getByRole('heading', { name: event.title })).toBeTruthy();
    expect(screen.getByRole('alert').textContent).toContain('Servis kapalı.');
  });

  it('olmayan etkinlikte bilet istemez', async () => {
    api.getEvent.mockRejectedValue(new ApiError(404, 'EVENT_NOT_FOUND', 'x'));
    render(<EventDetailView eventId="yok" />);
    await flush();
    expect(screen.getByRole('heading', { name: 'Etkinlik bulunamadı' })).toBeTruthy();
    expect(api.listTicketTypes).not.toHaveBeenCalled();
  });
});
