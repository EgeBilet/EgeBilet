'use client';

import { useRouter } from 'next/navigation';
import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { setUnauthorizedHandler } from '../api/client';
import type { Credentials } from '../api/types';
import { loginPath } from './redirect';
import { authService, type NewAccount } from './service';
import { decodeSession, tokenStore, type Session } from './token';

interface Auth {
  /** undefined: henüz okunmadı (sunucuda sessionStorage yok). */
  session: Session | null | undefined;
  /** Oturum 401 ile veya token süresi dolduğu için düştü. */
  expired: boolean;
  login: (credentials: Credentials) => Promise<void>;
  /** Yalnızca hesabı açar; oturum için ardından giriş yapılır. */
  register: (account: NewAccount) => Promise<void>;
  logout: () => void;
}

const AuthContext = createContext<Auth | null>(null);

function readSession() {
  const token = tokenStore.get();
  const session = token ? decodeSession(token) : null;
  if (token && !session) tokenStore.clear();
  return session;
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<Session | null>();
  const [expired, setExpired] = useState(false);
  const router = useRouter();

  const expire = useCallback(() => {
    tokenStore.clear();
    setSession(null);
    setExpired(true);
  }, []);

  // Sayfa açıkken süre dolarsa oturum kapanır; korumalı sayfadaysa RequireAuth girişe götürür.
  useEffect(() => {
    const expiresAt = session?.expiresAt;
    if (!expiresAt) return;
    const check = () => {
      if (Date.now() >= expiresAt) expire();
    };
    const timer = setTimeout(check, expiresAt - Date.now());
    // Uyuyan bilgisayarda zamanlayıcı gecikir; sekmeye dönünce tekrar bakılır.
    document.addEventListener('visibilitychange', check);
    return () => {
      clearTimeout(timer);
      document.removeEventListener('visibilitychange', check);
    };
  }, [session, expire]);

  useEffect(() => {
    setUnauthorizedHandler(() => {
      expire();
      const { pathname, search } = window.location;
      if (pathname !== '/login') router.replace(loginPath(pathname + search));
    });
    setSession(readSession());
  }, [router, expire]);

  const actions = useMemo(
    () => ({
      async login(credentials: Credentials) {
        const { accessToken } = await authService.login(credentials);
        const next = decodeSession(accessToken);
        if (!next) throw new Error('Geçersiz token');
        tokenStore.set(accessToken);
        setExpired(false);
        setSession(next);
      },
      async register(account: NewAccount) {
        await authService.register(account);
      },
      logout() {
        tokenStore.clear();
        // Tam yükleme: bellekteki kullanıcı verisi de temizlenir.
        window.location.assign('/');
      },
    }),
    [],
  );

  return <AuthContext.Provider value={{ session, expired, ...actions }}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const auth = useContext(AuthContext);
  if (!auth) throw new Error('useAuth, AuthProvider içinde kullanılmalı');
  return auth;
}
