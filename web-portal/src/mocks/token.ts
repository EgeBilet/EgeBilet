import type { Role } from '../api/types';

const encode = (value: object) =>
  btoa(String.fromCharCode(...new TextEncoder().encode(JSON.stringify(value)))).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');

/** İmzasız örnek token. Gerçek token'ı Identity servisi üretir. */
export function mockToken(user: { userId: string; email: string; role: Role }, ttlSeconds = 3600) {
  const exp = Math.floor(Date.now() / 1000) + ttlSeconds;
  return `${encode({ alg: 'none' })}.${encode({ sub: user.userId, email: user.email, role: user.role, exp })}.mock`;
}
