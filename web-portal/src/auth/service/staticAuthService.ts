import { ApiError } from '../../api/errors';
import { mockToken } from '../../mocks/token';
import { SEED_USERS, type MockUser } from '../../mocks/users';
import type { AuthService } from './types';

// GEÇİCİ: Identity servisi (IDN-02) hazır olana kadar statik veriyle çalışır, ağ isteği atmaz.
// API'ye geçiş: docs/web-portal-03.md.
const KEY = 'egebilet.staticUsers';
const TTL_SECONDS = 3600;

/** Örnek hesaplar ve bu sekmede kayıt olanlar. */
function readUsers(): MockUser[] {
  const saved = sessionStorage.getItem(KEY);
  return [...SEED_USERS, ...(saved ? (JSON.parse(saved) as MockUser[]) : [])];
}

const findByEmail = (email: string) => readUsers().find((user) => user.email.toLowerCase() === email.toLowerCase());

/** delayMs: gönderim sırasındaki (buton kapalı) hal ekranda görülebilsin. */
export function createStaticAuthService(delayMs = 400): AuthService {
  const wait = () => new Promise((resolve) => setTimeout(resolve, delayMs));

  return {
    async register(account) {
      await wait();
      if (findByEmail(account.email)) throw new ApiError(409, 'EMAIL_TAKEN', 'Bu e-posta zaten kayıtlı.');
      const userId = crypto.randomUUID();
      const registered = readUsers().slice(SEED_USERS.length);
      sessionStorage.setItem(KEY, JSON.stringify([...registered, { ...account, userId }]));
      return { userId };
    },

    async login({ email, password }) {
      await wait();
      const user = findByEmail(email);
      if (!user || user.password !== password) throw new ApiError(401, 'BAD_CREDENTIALS', 'E-posta veya parola hatalı.');
      return { accessToken: mockToken(user, TTL_SECONDS), expiresIn: TTL_SECONDS };
    },
  };
}
