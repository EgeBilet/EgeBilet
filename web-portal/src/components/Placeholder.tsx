import { Card } from './Card';

/** Ekranlar sonraki issue'larda gelecek. */
export function Placeholder({ title, issue }: { title: string; issue: string }) {
  return (
    <>
      <h1>{title}</h1>
      <Card><p className="muted">Bu ekran {issue} kapsamında yapılacak.</p></Card>
    </>
  );
}
