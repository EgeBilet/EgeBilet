// docs/mimari-akis.md "REST sözleşmeleri" bölümüyle birebir. Tutarlar kuruş, tarihler ISO-8601 UTC.
export type Role = 'USER' | 'ORGANIZER';

export type OrderStatus = 'PENDING' | 'AWAITING_PAYMENT' | 'PAID' | 'COMPLETED' | 'CANCELLED' | 'REFUND_PENDING' | 'REFUNDED';

export type OrderReason =
  | 'SOLD_OUT'
  | 'TICKET_TYPE_NOT_FOUND'
  | 'PAYMENT_FAILED'
  | 'RESERVATION_EXPIRED'
  | 'TIMEOUT'
  | 'TICKET_UNAVAILABLE';

export interface Credentials { email: string; password: string }
export interface LoginResponse { accessToken: string; expiresIn: number }

export interface EventSummary { id: string; title: string; startsAt: string; venue: string }
export interface EventDetail extends EventSummary { description: string }
export type NewEvent = Omit<EventDetail, 'id'>;

export interface TicketType { id: string; name: string; price: number; currency: string; available: number }
export interface NewTicketType { name: string; price: number; currency: string; quantity: number }

export interface Order {
  orderId: string;
  status: OrderStatus;
  reason: OrderReason | null;
  amount: number | null;
  currency: string | null;
  eventTitle: string | null;
  expiresAt: string | null;
}

export interface Ticket { ticketCode: string; eventTitle: string; ticketType: string }
