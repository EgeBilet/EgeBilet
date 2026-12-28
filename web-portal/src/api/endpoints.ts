import { request } from './client';
import type {
  Credentials, EventDetail, EventSummary, LoginResponse, NewEvent, NewTicketType, Order, OrderStatus, Role, Ticket, TicketType,
} from './types';

export const api = {
  register: (body: Credentials & { role: Role }) => request<{ userId: string }>('/auth/register', { method: 'POST', body, anonymous: true }),
  login: (body: Credentials) => request<LoginResponse>('/auth/login', { method: 'POST', body, anonymous: true }),

  listEvents: (signal?: AbortSignal) => request<EventSummary[]>('/events', { signal }),
  getEvent: (id: string, signal?: AbortSignal) => request<EventDetail>(`/events/${encodeURIComponent(id)}`, { signal }),
  createEvent: (body: NewEvent) => request<{ id: string }>('/events', { method: 'POST', body }),

  listTicketTypes: (eventId: string, signal?: AbortSignal) =>
    request<TicketType[]>(`/events/${encodeURIComponent(eventId)}/ticket-types`, { signal }),
  createTicketType: (eventId: string, body: NewTicketType) =>
    request<{ id: string }>(`/events/${encodeURIComponent(eventId)}/ticket-types`, { method: 'POST', body }),

  /** Her satın alma denemesi için tek bir idempotencyKey üretin ve tekrarlarda aynısını gönderin. */
  createOrder: (body: { ticketTypeId: string; quantity: number }, idempotencyKey: string) =>
    request<{ orderId: string; status: OrderStatus }>('/orders', {
      method: 'POST', body, headers: { 'Idempotency-Key': idempotencyKey },
    }),
  getOrder: (orderId: string, signal?: AbortSignal) => request<Order>(`/orders/${encodeURIComponent(orderId)}`, { signal }),
  getPaymentSession: (orderId: string, signal?: AbortSignal) =>
    request<{ paymentUrl: string }>(`/payments/${encodeURIComponent(orderId)}/session`, { signal }),

  myTickets: (signal?: AbortSignal) => request<Ticket[]>('/tickets/me', { signal }),
};
