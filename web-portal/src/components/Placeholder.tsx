import Link from 'next/link';
import { Card } from './Card';

/** Ekranlar sonraki issue'larda gelecek. */
export function Placeholder({ title, message = 'Bu ekran çok yakında burada olacak.' }: { title: string; message?: string }) {
  return (
    <>
      <h1>{title}</h1>
      <Card className="empty">
        <p className="muted">{message}</p>
        <Link href="/" className="button button--secondary">Etkinliklere göz at</Link>
      </Card>
    </>
  );
}
