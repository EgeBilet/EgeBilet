'use client';

import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { useEffect, useState } from 'react';
import logo from '../assets/logo/logo-koyu-zemin.svg';
import { useAuth } from '../auth/AuthContext';

export function Header() {
  const { session, logout } = useAuth();
  const [open, setOpen] = useState(false);
  const pathname = usePathname();

  useEffect(() => setOpen(false), [pathname]);

  const links = !session
    ? [['/', 'Etkinlikler'], ['/login', 'Giriş yap'], ['/register', 'Kayıt ol']]
    : session.role === 'ORGANIZER'
      ? [['/', 'Etkinlikler'], ['/organizer/events', 'Etkinliklerim'], ['/organizer/events/new', 'Etkinlik ekle']]
      : [['/', 'Etkinlikler'], ['/tickets', 'Biletlerim']];

  return (
    <header className="header">
      <Link href="/" className="header__logo"><img src={logo.src} alt="EgeBilet ana sayfa" /></Link>
      <button type="button" className="header__toggle" aria-label="Menü" aria-expanded={open} aria-controls="main-nav" onClick={() => setOpen(!open)}>
        <svg width="24" height="24" viewBox="0 0 24 24" aria-hidden="true">
          <path d="M3 6H21M3 12H21M3 18H21" stroke="currentColor" strokeWidth="2" strokeLinecap="round" />
        </svg>
      </button>
      <nav id="main-nav" className={`header__nav${open ? ' header__nav--open' : ''}`}>
        {links.map(([href, label]) => (
          <Link key={href} href={href} className={`header__link${pathname === href ? ' active' : ''}`} aria-current={pathname === href ? 'page' : undefined}>
            {label}
          </Link>
        ))}
        {session && <button type="button" className="header__link" onClick={logout}>Çıkış</button>}
      </nav>
    </header>
  );
}
