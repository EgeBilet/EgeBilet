'use client';

import Link from 'next/link';
import { useRouter, useSearchParams } from 'next/navigation';
import { toApiError } from '../../api/errors';
import type { Role } from '../../api/types';
import { useAuth } from '../../auth/AuthContext';
import { authLink } from '../../auth/redirect';
import { useAuthForm } from '../../auth/useAuthForm';
import { PASSWORD_MIN, validateRegister } from '../../auth/validation';
import { AuthLayout } from '../../components/AuthLayout';
import { Button } from '../../components/Button';
import { ErrorAlert } from '../../components/ErrorAlert';
import { Field } from '../../components/Field';
import { RolePicker } from '../../components/RolePicker';

export function RegisterForm() {
  const { register } = useAuth();
  const router = useRouter();
  const from = useSearchParams().get('from');

  const { values, errors, submitError, busy, setValue, handleSubmit } = useAuthForm({
    initial: { email: '', password: '', role: 'USER' as Role },
    validate: validateRegister,
    async onSubmit(account) {
      await register(account);
      const login = authLink('/login', from);
      router.replace(`${login}${from ? '&' : '?'}registered=1`);
    },
    fieldErrorsFrom: (error) => (toApiError(error).status === 409 ? { email: 'Bu e-posta zaten kayıtlı.' } : undefined),
  });

  return (
    <AuthLayout title="Kayıt ol">
      <ErrorAlert error={submitError} />
      <form className="auth__form" onSubmit={handleSubmit} noValidate>
        <Field label="E-posta" name="email" type="email" autoComplete="email" placeholder="ornek@eposta.com" required
          value={values.email} error={errors.email} onChange={(e) => setValue('email', e.target.value)} />
        <Field label="Parola" name="password" type="password" autoComplete="new-password" placeholder={`En az ${PASSWORD_MIN} karakter`} required
          value={values.password} error={errors.password} onChange={(e) => setValue('password', e.target.value)} />
        <RolePicker value={values.role} onChange={(role) => setValue('role', role)} />
        <Button type="submit" block busy={busy}>{busy ? 'Kaydediliyor…' : 'Kayıt ol'}</Button>
      </form>
      <p className="auth__switch">Hesabın var mı? <Link href={authLink('/login', from)}>Giriş yap</Link></p>
    </AuthLayout>
  );
}
