import type { Role } from '../api/types';

export interface MockUser { userId: string; email: string; password: string; role: Role }

// Yalnızca geliştirme için örnek hesaplar; gerçek bir sistemde geçerli değil.
export const SEED_USERS: readonly MockUser[] = [
  { userId: 'u-1', email: 'user@egebilet.test', password: 'mock-parola', role: 'USER' },
  { userId: 'u-2', email: 'organizator@egebilet.test', password: 'mock-parola', role: 'ORGANIZER' },
];
