'use client';

import { useRouter, useSearchParams } from 'next/navigation';
import { useState, type FormEvent } from 'react';
import { toApiError } from '../../api/errors';
import { useAuth } from '../../auth/AuthContext';
import { safeReturnPath } from '../../auth/redirect';
import { Alert } from '../../components/Alert';
import { Button } from '../../components/Button';
import { Card } from '../../components/Card';
import { ErrorAlert } from '../../components/ErrorAlert';
import { Field } from '../../components/Field';

// Token saklama ve dönüş adresi için sade form; tasarım ve kayıt ekranı WEB-03'te.
export function LoginForm() {
  const { login, expired } = useAuth();
  const router = useRouter();
  const from = useSearchParams().get('from');
  const [error, setError] = useState<unknown>(null);
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    setBusy(true);
    setError(null);
    try {
      await login({ email: String(form.get('email')), password: String(form.get('password')) });
      router.replace(safeReturnPath(from, window.location.origin));
    } catch (e) {
      setError(e);
      setBusy(false);
    }
  }

  return (
    <Card narrow>
      <h1>Tekrar hoş geldin</h1>
      {expired && <Alert>Oturumun sona erdi, tekrar giriş yap.</Alert>}
      {error && toApiError(error).status === 401
        ? <Alert tone="error">E-posta veya parola hatalı.</Alert>
        : <ErrorAlert error={error} />}
      <form onSubmit={submit} style={{ display: 'contents' }}>
        <Field label="E-posta" name="email" type="email" autoComplete="email" required />
        <Field label="Parola" name="password" type="password" autoComplete="current-password" required />
        <Button type="submit" block busy={busy}>Giriş yap</Button>
      </form>
    </Card>
  );
}
