'use client';

import { usePathname, useRouter } from 'next/navigation';
import { useEffect, type ReactNode } from 'react';
import type { Role } from '../api/types';
import { Alert } from '../components/Alert';
import { useAuth } from './AuthContext';
import { loginPath } from './redirect';

export function RequireAuth({ role, children }: { role: Role; children: ReactNode }) {
  const { session } = useAuth();
  const router = useRouter();
  const pathname = usePathname();

  useEffect(() => {
    if (session === null) router.replace(loginPath(pathname + window.location.search));
  }, [session, pathname, router]);

  if (!session) return null;
  if (session.role !== role) return <Alert tone="error">Bu sayfayı görme yetkiniz yok.</Alert>;
  return children;
}
