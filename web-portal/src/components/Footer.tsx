'use client';

import Link from 'next/link';
import { useAuth } from '../auth/AuthContext';

export function Footer() {
  const { session } = useAuth();
  return (
    <footer className="footer">
      <strong>egebilet · Ege’nin etkinlik bileti</strong>
      <nav aria-label="Alt menü">
        <Link href="/">Etkinlikler</Link>
        {session?.role === 'USER' && <Link href="/tickets">Biletlerim</Link>}
      </nav>
    </footer>
  );
}
