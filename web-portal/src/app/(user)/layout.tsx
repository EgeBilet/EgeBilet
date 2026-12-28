import type { ReactNode } from 'react';
import { RequireAuth } from '../../auth/RequireAuth';

export default function Layout({ children }: { children: ReactNode }) {
  return <RequireAuth role="USER">{children}</RequireAuth>;
}
