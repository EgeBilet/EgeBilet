import type { Role } from '../api/types';

// sessionStorage: ödeme sağlayıcısından dönüşte token kaybolmaz.
const KEY = 'egebilet.accessToken';

export interface Session {
  userId: string;
  email: string;
  role: Role;
  /** Token'ın geçersiz olacağı an (ms). */
  expiresAt?: number;
}

/** İmzayı doğrulamaz; doğrulama sunucunun işi. Buradaki bilgi yalnızca ekranı düzenler. */
export function decodeSession(token: string, now = Date.now()): Session | null {
  try {
    const base64 = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const bytes = Uint8Array.from(atob(base64), (c) => c.charCodeAt(0));
    const { sub, email, role, exp } = JSON.parse(new TextDecoder().decode(bytes));
    if (!sub || (role !== 'USER' && role !== 'ORGANIZER')) return null;
    if (typeof exp === 'number' && exp * 1000 <= now) return null;
    return { userId: sub, email, role, expiresAt: typeof exp === 'number' ? exp * 1000 : undefined };
  } catch {
    return null;
  }
}

export const tokenStore = {
  get: () => sessionStorage.getItem(KEY),
  set: (token: string) => sessionStorage.setItem(KEY, token),
  clear: () => sessionStorage.removeItem(KEY),
};
