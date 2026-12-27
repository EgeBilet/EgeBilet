import type { ReactNode } from 'react';
import { Card } from './Card';

/** Giriş ve kayıt ekranlarının iskeleti: tanıtım paneli ve form kartı (Figma 1A / 1B). */
export function AuthLayout({ title, children }: { title: string; children: ReactNode }) {
  return (
    <div className="auth">
      <div className="auth__hero">
        <svg viewBox="0 0 680 900" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
          <circle cx="560" cy="500" r="230" fill="#2e4a7d" />
          <circle cx="560" cy="500" r="96" fill="#c6f135" />
          <path d="M0 612C136 486 238 720 374 612S578 522 680 612V900H0Z" fill="#c6f135" fillOpacity=".22" />
          <path d="M0 738C136 612 238 846 374 738S578 648 680 738V900H0Z" fill="#c6f135" fillOpacity=".4" />
        </svg>
        <p className="auth__headline">Ege’de ne oluyor, hemen yerini al.</p>
        <p className="auth__lead">Konser, tiyatro ve buluşmalar için biletin QR koduyla e-postanda.</p>
      </div>
      <Card className="auth__card">
        <h1>{title}</h1>
        {children}
      </Card>
    </div>
  );
}
