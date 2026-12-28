import Link from 'next/link';
import { Card } from './Card';

/** Ekranlar sonraki issue'larda gelecek. */
export function Placeholder({ title }: { title: string }) {
  return (
    <>
      <h1>{title}</h1>
      <Card className="empty">
        <p className="muted">Bu ekran çok yakında burada olacak.</p>
        <Link href="/" className="button button--secondary">Etkinliklere göz at</Link>
      </Card>
    </>
  );
}
