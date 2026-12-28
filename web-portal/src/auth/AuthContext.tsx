'use client';

import { useRouter } from 'next/navigation';
import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { setUnauthorizedHandler } from '../api/client';
import { api } from '../api/endpoints';
import type { Credentials } from '../api/types';
import { loginPath } from './redirect';
import { decodeSession, tokenStore, type Session } from './token';

interface Auth {
  /** undefined: henüz okunmadı (sunucuda sessionStorage yok). */
  session: Session | null | undefined;
  /** Oturum 401 ile düştü. */
  expired: boolean;
  login: (credentials: Credentials) => Promise<void>;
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

  useEffect(() => {
    setUnauthorizedHandler(() => {
      tokenStore.clear();
      setSession(null);
      setExpired(true);
      const { pathname, search } = window.location;
      if (pathname !== '/login') router.replace(loginPath(pathname + search));
    });
    setSession(readSession());
  }, [router]);

  const actions = useMemo(
    () => ({
      async login(credentials: Credentials) {
        const { accessToken } = await api.login(credentials);
        const next = decodeSession(accessToken);
        if (!next) throw new Error('Geçersiz token');
        tokenStore.set(accessToken);
        setExpired(false);
        setSession(next);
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
