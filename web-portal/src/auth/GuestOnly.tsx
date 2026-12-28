'use client';

import { useRouter, useSearchParams } from 'next/navigation';
import { useEffect, type ReactNode } from 'react';
import { useAuth } from './AuthContext';
import { safeReturnPath } from './redirect';

/** Giriş ve kayıt sayfaları: oturum varsa (yeni açıldıysa da) dönüş adresine gider. */
export function GuestOnly({ children }: { children: ReactNode }) {
  const { session } = useAuth();
  const router = useRouter();
  const from = useSearchParams().get('from');

  useEffect(() => {
    if (session) router.replace(safeReturnPath(from, window.location.origin));
  }, [session, from, router]);

  return session ? null : children;
}
