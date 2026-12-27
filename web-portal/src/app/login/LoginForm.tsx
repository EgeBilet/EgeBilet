'use client';

import Link from 'next/link';
import { useRouter, useSearchParams } from 'next/navigation';
import { toApiError } from '../../api/errors';
import { useAuth } from '../../auth/AuthContext';
import { authLink, safeReturnPath } from '../../auth/redirect';
import { useAuthForm } from '../../auth/useAuthForm';
import { validateLogin } from '../../auth/validation';
import { Alert } from '../../components/Alert';
import { AuthLayout } from '../../components/AuthLayout';
import { Button } from '../../components/Button';
import { ErrorAlert } from '../../components/ErrorAlert';
import { Field } from '../../components/Field';

export function LoginForm() {
  const { login, expired } = useAuth();
  const router = useRouter();
  const params = useSearchParams();
  const from = params.get('from');
  const registered = params.get('registered') === '1';

  const { values, errors, submitError, busy, setValue, handleSubmit } = useAuthForm({
    initial: { email: '', password: '' },
    validate: validateLogin,
    async onSubmit(credentials) {
      await login(credentials);
      router.replace(safeReturnPath(from, window.location.origin));
    },
  });

  return (
    <AuthLayout title="Tekrar hoş geldin">
      {expired && <Alert>Oturumun sona erdi, tekrar giriş yap.</Alert>}
      {registered && !submitError && <Alert>Hesabın oluşturuldu. Şimdi giriş yapabilirsin.</Alert>}
      {submitError && toApiError(submitError).status === 401
        ? <Alert tone="error">E-posta veya parola hatalı.</Alert>
        : <ErrorAlert error={submitError} />}
      <form className="auth__form" onSubmit={handleSubmit} noValidate>
        <Field label="E-posta" name="email" type="email" autoComplete="email" placeholder="ornek@eposta.com" required
          value={values.email} error={errors.email} onChange={(e) => setValue('email', e.target.value)} />
        <Field label="Parola" name="password" type="password" autoComplete="current-password" required
          value={values.password} error={errors.password} onChange={(e) => setValue('password', e.target.value)} />
        <Button type="submit" block busy={busy}>{busy ? 'Giriş yapılıyor…' : 'Giriş yap'}</Button>
      </form>
      <p className="auth__switch">Hesabın yok mu? <Link href={authLink('/register', from)}>Kayıt ol</Link></p>
    </AuthLayout>
  );
}
