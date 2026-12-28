import type { EventDetail, OrderReason, OrderStatus, Role, TicketType } from '../api/types';

export interface MockUser { userId: string; email: string; password: string; role: Role }
export interface MockOrder {
  orderId: string; userId: string; ticketTypeId: string; quantity: number; idempotencyKey: string;
  status: OrderStatus; reason: OrderReason | null; createdAt: number; paymentStartedAt?: number;
}

interface Db {
  users: MockUser[];
  events: (EventDetail & { organizerId: string })[];
  ticketTypes: (TicketType & { eventId: string })[];
  orders: MockOrder[];
}

// Yalnızca mock için örnek hesaplar; gerçek bir sistemde geçerli değil.
const seed = (): Db => ({
  users: [
    { userId: 'u-1', email: 'user@egebilet.test', password: 'mock-parola', role: 'USER' },
    { userId: 'u-2', email: 'organizator@egebilet.test', password: 'mock-parola', role: 'ORGANIZER' },
  ],
  events: [
    { id: 'e-1', organizerId: 'u-2', title: 'Kordon Caz Gecesi', startsAt: '2027-01-15T17:00:00Z', venue: 'Kordon Sahnesi, İzmir', description: 'Deniz kenarında açık hava caz konseri.' },
    { id: 'e-2', organizerId: 'u-2', title: 'Efes Antik Konserleri', startsAt: '2027-01-22T16:30:00Z', venue: 'Selçuk, İzmir', description: 'Antik tiyatroda konser.' },
  ],
  ticketTypes: [
    { id: 't-1', eventId: 'e-1', name: 'Genel giriş', price: 15050, currency: 'TRY', available: 42 },
    { id: 't-2', eventId: 'e-1', name: 'Ön sıra', price: 32000, currency: 'TRY', available: 8 },
    { id: 't-3', eventId: 'e-2', name: 'Genel giriş', price: 32000, currency: 'TRY', available: 0 },
  ],
  orders: [],
});

// Sayfa yenilense de (ör. ödeme dönüşü) mock verisi kaybolmasın.
const KEY = 'egebilet.mockDb';

export let db: Db = load();

function load(): Db {
  const saved = sessionStorage.getItem(KEY);
  return saved ? JSON.parse(saved) : seed();
}
export const save = () => sessionStorage.setItem(KEY, JSON.stringify(db));
export function resetDb() {
  sessionStorage.removeItem(KEY);
  db = seed();
}
