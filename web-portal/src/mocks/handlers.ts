import { delay, http, HttpResponse, passthrough } from 'msw';
import type { Credentials, NewEvent, NewTicketType, OrderReason, Role } from '../api/types';
import { decodeSession } from '../auth/token';
import { db, save, type MockOrder } from './db';
import { mockToken } from './token';

const BASE = process.env.NEXT_PUBLIC_API_BASE_URL || '/api/v1';
const url = (path: string) => `${BASE}${path}`;
const LATENCY = process.env.NODE_ENV === 'test' ? 0 : 300;

// api: kayıt ve giriş gerçek gateway'e gider, diğer uçlar mock kalır.
const REAL_AUTH = process.env.NEXT_PUBLIC_AUTH_SOURCE === 'api';

const fail = (status: number, code: string, message: string) =>
  HttpResponse.json({ code, message, correlationId: crypto.randomUUID() }, { status });

/** Oturumu döner; yoksa veya rol uymuyorsa hata yanıtı. */
function authorize(request: Request, role?: Role) {
  const session = decodeSession(request.headers.get('Authorization')?.replace('Bearer ', '') ?? '');
  if (!session) return { error: fail(401, 'UNAUTHORIZED', 'Oturumunuz sona erdi. Lütfen tekrar giriş yapın.') };
  if (role && session.role !== role) return { error: fail(403, 'FORBIDDEN', 'Bu işlem için yetkiniz yok.') };
  return { session };
}

/**
 * Siparişi zamana göre ilerletir: 2 sn sonra AWAITING_PAYMENT; ödeme adresi alındıktan 5 sn sonra COMPLETED.
 * Hata yolları: adet 10 → ödeme başarısız, adet 9 → bilet verilemez ve iade edilir,
 * adet 8 → 70 sn PENDING kalıp TIMEOUT, tükenmiş bilet → SOLD_OUT, 10 dk ödeme yok → süre doldu.
 */
function advance(order: MockOrder) {
  const type = db.ticketTypes.find((t) => t.id === order.ticketTypeId)!;
  const age = Date.now() - order.createdAt;
  const sincePayment = order.paymentStartedAt ? Date.now() - order.paymentStartedAt : 0;
  const cancel = (reason: OrderReason) => Object.assign(order, { status: 'CANCELLED', reason });
  const release = () => (type.available += order.quantity);

  if (order.status === 'PENDING') {
    if (order.quantity === 8) {
      if (age > 70_000) cancel('TIMEOUT');
    } else if (age > 2000) {
      if (type.available < order.quantity) cancel('SOLD_OUT');
      else {
        type.available -= order.quantity;
        order.status = 'AWAITING_PAYMENT';
      }
    }
  } else if (order.status === 'AWAITING_PAYMENT') {
    if (sincePayment > 5000) {
      if (order.quantity === 10) {
        cancel('PAYMENT_FAILED');
        release();
      } else order.status = order.quantity === 9 ? 'PAID' : 'COMPLETED';
    } else if (!order.paymentStartedAt && age > 10 * 60_000) {
      cancel('RESERVATION_EXPIRED');
      release();
    }
  } else if (order.status === 'PAID' && sincePayment > 9000) {
    Object.assign(order, { status: 'REFUND_PENDING', reason: 'TICKET_UNAVAILABLE' });
  } else if (order.status === 'REFUND_PENDING' && sincePayment > 14_000) {
    order.status = 'REFUNDED';
    release();
  }
  save();
}

function findOrder(orderId: unknown, userId: string) {
  const order = db.orders.find((o) => o.orderId === orderId);
  if (!order) return { error: fail(404, 'ORDER_NOT_FOUND', 'Sipariş bulunamadı.') };
  if (order.userId !== userId) return { error: fail(403, 'FORBIDDEN', 'Bu sipariş size ait değil.') };
  advance(order);
  return { order };
}

export const handlers = [
  http.all(`${BASE}/*`, async () => {
    await delay(LATENCY);
  }),

  http.post(url('/auth/register'), async ({ request }) => {
    if (REAL_AUTH) return passthrough();
    const body = (await request.json()) as Credentials & { role: Role };
    if (!body.email || !body.password) return fail(400, 'VALIDATION', 'E-posta ve parola zorunlu.');
    body.email = body.email.toLowerCase();
    if (db.users.some((u) => u.email === body.email)) return fail(409, 'EMAIL_TAKEN', 'Bu e-posta zaten kayıtlı.');
    const userId = crypto.randomUUID();
    db.users.push({ ...body, userId });
    save();
    return HttpResponse.json({ userId }, { status: 201 });
  }),

  http.post(url('/auth/login'), async ({ request }) => {
    if (REAL_AUTH) return passthrough();
    const { email, password } = (await request.json()) as Credentials;
    const user = db.users.find((u) => u.email === email.toLowerCase() && u.password === password);
    if (!user) return fail(401, 'BAD_CREDENTIALS', 'E-posta veya parola hatalı.');
    return HttpResponse.json({ accessToken: mockToken(user), expiresIn: 3600 });
  }),

  http.get(url('/events'), () =>
    HttpResponse.json(db.events.map(({ id, title, startsAt, venue }) => ({ id, title, startsAt, venue }))),
  ),

  http.get(url('/events/:id'), ({ params }) => {
    const event = db.events.find((e) => e.id === params.id);
    if (!event) return fail(404, 'EVENT_NOT_FOUND', 'Etkinlik bulunamadı.');
    const { organizerId: _, ...detail } = event;
    return HttpResponse.json(detail);
  }),

  http.post(url('/events'), async ({ request }) => {
    const { session, error } = authorize(request, 'ORGANIZER');
    if (error) return error;
    const body = (await request.json()) as NewEvent;
    if (!body.title || !body.startsAt || !body.venue) return fail(400, 'VALIDATION', 'Ad, tarih ve mekân zorunlu.');
    const id = crypto.randomUUID();
    db.events.push({ ...body, id, organizerId: session.userId });
    save();
    return HttpResponse.json({ id }, { status: 201 });
  }),

  http.get(url('/events/:id/ticket-types'), ({ params }) => {
    if (!db.events.some((e) => e.id === params.id)) return fail(404, 'EVENT_NOT_FOUND', 'Etkinlik bulunamadı.');
    return HttpResponse.json(db.ticketTypes.filter((t) => t.eventId === params.id).map(({ eventId: _, ...type }) => type));
  }),

  http.post(url('/events/:id/ticket-types'), async ({ request, params }) => {
    const { session, error } = authorize(request, 'ORGANIZER');
    if (error) return error;
    const event = db.events.find((e) => e.id === params.id);
    if (!event) return fail(404, 'EVENT_NOT_FOUND', 'Etkinlik henüz hazır değil.');
    if (event.organizerId !== session.userId) return fail(403, 'FORBIDDEN', 'Bu etkinlik size ait değil.');
    const { quantity, ...body } = (await request.json()) as NewTicketType;
    const id = crypto.randomUUID();
    db.ticketTypes.push({ ...body, id, eventId: event.id, available: quantity });
    save();
    return HttpResponse.json({ id }, { status: 201 });
  }),

  http.post(url('/orders'), async ({ request }) => {
    const { session, error } = authorize(request, 'USER');
    if (error) return error;
    const idempotencyKey = request.headers.get('Idempotency-Key');
    const { ticketTypeId, quantity } = (await request.json()) as { ticketTypeId: string; quantity: number };
    if (!idempotencyKey || !Number.isInteger(quantity) || quantity < 1 || quantity > 10 || !db.ticketTypes.some((t) => t.id === ticketTypeId)) {
      return fail(400, 'VALIDATION', 'Bilet türünü ve adedi (1–10) kontrol edin.');
    }
    let order = db.orders.find((o) => o.userId === session.userId && o.idempotencyKey === idempotencyKey);
    if (!order) {
      order = { orderId: crypto.randomUUID(), userId: session.userId, ticketTypeId, quantity, idempotencyKey, status: 'PENDING', reason: null, createdAt: Date.now() };
      db.orders.push(order);
      save();
    }
    return HttpResponse.json({ orderId: order.orderId, status: order.status }, { status: 202 });
  }),

  http.get(url('/orders/:id'), ({ request, params }) => {
    const { session, error } = authorize(request);
    if (error) return error;
    const found = findOrder(params.id, session.userId);
    if (found.error) return found.error;
    const { orderId, status, reason, ticketTypeId, quantity, createdAt } = found.order;
    const type = db.ticketTypes.find((t) => t.id === ticketTypeId)!;
    const reserved = status !== 'PENDING' && reason !== 'SOLD_OUT' && reason !== 'TIMEOUT';
    return HttpResponse.json({
      orderId,
      status,
      reason,
      amount: reserved ? type.price * quantity : null,
      currency: reserved ? type.currency : null,
      eventTitle: reserved ? db.events.find((e) => e.id === type.eventId)!.title : null,
      expiresAt: reserved ? new Date(createdAt + 10 * 60_000).toISOString() : null,
    });
  }),

  http.get(url('/payments/:orderId/session'), ({ request, params }) => {
    const { session, error } = authorize(request);
    if (error) return error;
    const found = findOrder(params.orderId, session.userId);
    if (found.error) return found.error;
    if (found.order.status !== 'AWAITING_PAYMENT') return fail(404, 'SESSION_NOT_FOUND', 'Ödeme oturumu henüz hazır değil.');
    found.order.paymentStartedAt ??= Date.now();
    save();
    return HttpResponse.json({ paymentUrl: `/orders/${found.order.orderId}` });
  }),

  http.get(url('/tickets/me'), ({ request }) => {
    const { session, error } = authorize(request, 'USER');
    if (error) return error;
    const tickets = db.orders
      .filter((o) => o.userId === session.userId && o.status === 'COMPLETED')
      .flatMap((o) => {
        const type = db.ticketTypes.find((t) => t.id === o.ticketTypeId)!;
        const eventTitle = db.events.find((e) => e.id === type.eventId)!.title;
        return Array.from({ length: o.quantity }, (_, i) => ({
          ticketCode: `EGB-${o.orderId.slice(0, 8).toUpperCase()}-${i + 1}`,
          eventTitle,
          ticketType: type.name,
        }));
      });
    return HttpResponse.json(tickets);
  }),
];
