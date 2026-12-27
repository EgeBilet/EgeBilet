import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, describe, expect, it, vi } from 'vitest';
import { request, setUnauthorizedHandler } from '../api/client';
import { api } from '../api/endpoints';
import { poll } from '../api/poll';
import { safeReturnPath } from '../auth/redirect';
import { decodeSession, tokenStore } from '../auth/token';
import { formatDateTime } from '../format';
import { resetDb } from '../mocks/db';
import { handlers } from '../mocks/handlers';
import { mockToken } from '../mocks/token';

const server = setupServer(...handlers);
const user = { userId: 'u-1', email: 'user@egebilet.test', role: 'USER' as const };

beforeAll(() => server.listen({ onUnhandledFrame: 'error' }));
afterEach(() => {
  server.resetHandlers();
  tokenStore.clear();
  resetDb();
  setUnauthorizedHandler(() => {});
});
afterAll(() => server.close());

describe('API istemcisi', () => {
  it('token varsa Authorization başlığıyla gönderir', async () => {
    let header: string | null = null;
    server.use(http.get('http://localhost/api/v1/tickets/me', ({ request }) => {
      header = request.headers.get('Authorization');
      return HttpResponse.json([]);
    }));
    tokenStore.set('abc');
    await api.myTickets();
    expect(header).toBe('Bearer abc');
  });

  it('ortak hata gövdesini ApiError olarak verir', async () => {
    await expect(api.getEvent('yok')).rejects.toMatchObject({
      status: 404, code: 'EVENT_NOT_FOUND', message: 'Etkinlik bulunamadı.', correlationId: expect.any(String),
    });
  });

  it('401 gelince yönlendirme işleyicisini çağırır', async () => {
    const handler = vi.fn();
    setUnauthorizedHandler(handler);
    await expect(api.myTickets()).rejects.toMatchObject({ status: 401 });
    expect(handler).toHaveBeenCalledOnce();
  });

  it('hatalı parolada yönlendirme yapmaz', async () => {
    const handler = vi.fn();
    setUnauthorizedHandler(handler);
    await expect(api.login({ email: user.email, password: 'yanlis' })).rejects.toMatchObject({ status: 401 });
    expect(handler).not.toHaveBeenCalled();
  });

  it('giriş ve kayıtta eski token göndermez', async () => {
    const headers: (string | null)[] = [];
    server.use(http.post('http://localhost/api/v1/auth/:action', ({ request }) => {
      headers.push(request.headers.get('Authorization'));
      return HttpResponse.json({});
    }));
    tokenStore.set('eski');
    await api.login({ email: user.email, password: 'x' });
    await api.register({ email: user.email, password: 'x', role: 'USER' });
    expect(headers).toEqual([null, null]);
  });

  it('JSON olmayan hata ve ağ hatasında anlaşılır mesaj verir', async () => {
    server.use(
      http.get('http://localhost/api/v1/a', () => new HttpResponse('<html>', { status: 502 })),
      http.get('http://localhost/api/v1/b', () => HttpResponse.error()),
    );
    await expect(request('/a')).rejects.toMatchObject({ status: 502, code: 'HTTP_502' });
    await expect(request('/b')).rejects.toMatchObject({ status: 0, code: 'NETWORK_ERROR' });
  });

  it('aynı Idempotency-Key aynı siparişi döner', async () => {
    tokenStore.set(mockToken(user));
    const body = { ticketTypeId: 't-1', quantity: 2 };
    const first = await api.createOrder(body, 'k1');
    expect((await api.createOrder(body, 'k1')).orderId).toBe(first.orderId);
  });
});

describe('token', () => {
  it('oturum bilgisini okur, süresi dolanı reddeder', () => {
    expect(decodeSession(mockToken(user))).toEqual({ ...user, expiresAt: expect.any(Number) });
    expect(decodeSession(mockToken(user, -1))).toBeNull();
    expect(decodeSession('bozuk')).toBeNull();
  });
});

describe('poll', () => {
  it('5xx sonrası tekrar dener, interval null dönünce durur', async () => {
    let calls = 0;
    server.use(http.get('http://localhost/api/v1/p', () =>
      ++calls === 1 ? new HttpResponse(null, { status: 500 }) : HttpResponse.json({ done: calls >= 3 })));
    const errors = vi.fn();
    await new Promise<void>((resolve) => {
      poll<{ done: boolean }>({
        fetcher: (signal) => request('/p', { signal }),
        interval: (data) => (data.done ? (resolve(), null) : 5),
        onData: () => {},
        onError: errors,
        errorIntervalMs: 5,
      });
    });
    await new Promise((r) => setTimeout(r, 30));
    expect(calls).toBe(3);
    expect(errors).toHaveBeenCalledOnce();
  });
});

describe('dönüş adresi', () => {
  it('yalnızca site içi adrese izin verir', () => {
    const origin = 'http://localhost';
    expect(safeReturnPath('/orders/1?x=2', origin)).toBe('/orders/1?x=2');
    for (const bad of [
      null, '//kotu.example', '/\\kotu.example', 'https://kotu.example/a',
      '/.//kotu.example', '/..//kotu.example', '/a/..//kotu.example', '/%2e//kotu.example', 'http://[',
      '/login', '/login/', '/register?x=1',
    ]) {
      expect(safeReturnPath(bad, origin)).toBe('/');
    }
  });
});

describe('tarih', () => {
  it('geçersiz değerde hata fırlatmaz', () => {
    expect(formatDateTime('x')).toBe('-');
    expect(formatDateTime('2027-01-15T17:00:00Z')).toContain('20:00');
  });
});
