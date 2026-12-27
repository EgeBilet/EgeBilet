'use client';

import { useEffect } from 'react';
import { Button } from '../components/Button';
import { Card } from '../components/Card';

/** Bir sayfa çizilirken beklenmeyen hata olursa üst menü kalır, bu kart gösterilir. */
export default function ErrorPage({ error, retry }: { error: Error; retry: () => void }) {
  useEffect(() => console.error(error), [error]);

  return (
    <Card narrow>
      <h1>Bir şeyler ters gitti</h1>
      <p className="muted">Sayfa gösterilemedi. Tekrar deneyebilirsin.</p>
      <Button onClick={() => retry()}>Tekrar dene</Button>
    </Card>
  );
}
