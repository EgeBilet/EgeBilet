import Link from 'next/link';

export function Footer() {
  return (
    <footer className="footer">
      <strong>egebilet · Ege’nin etkinlik bileti</strong>
      <nav aria-label="Alt menü">
        <Link href="/">Etkinlikler</Link>
        <Link href="/tickets">Biletlerim</Link>
      </nav>
    </footer>
  );
}
