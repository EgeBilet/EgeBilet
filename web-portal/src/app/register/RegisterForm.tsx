'use client';

import Link from 'next/link';
import { useRouter, useSearchParams } from 'next/navigation';
import { useRef } from 'react';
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
import { PasswordField } from '../../components/PasswordField';
import { RolePicker } from '../../components/RolePicker';

export function RegisterForm() {
  const { register, login } = useAuth();
  const router = useRouter();
  const from = useSearchParams().get('from');
  // Sonucu bilinmeyen (zaman aşımı, 5xx) son denemenin e-postası.
  const uncertainEmail = useRef<string | null>(null);

  const { values, errors, submitError, busy, setValue, handleSubmit } = useAuthForm({
    initial: { email: '', password: '', passwordConfirm: '', role: 'USER' as Role },
    validate: validateRegister,
    async onSubmit({ passwordConfirm: _, ...account }) {
      try {
        await register(account);
      } catch (error) {
        const { status } = toApiError(error);
        if (status === 0 || status >= 500) uncertainEmail.current = account.email;
        // Önceki deneme sunucuda tamamlanmış olabilir: parola tutuyorsa hesap bu kişinindir.
        if (status === 409 && uncertainEmail.current === account.email) {
          try {
            await login({ email: account.email, password: account.password });
            return;
          } catch {
            throw error;
          }
        }
        throw error;
      }
      const loginPage = authLink('/login', from);
      router.replace(`${loginPage}${from ? '&' : '?'}registered=1`);
    },
    fieldErrorsFrom: (error) => (toApiError(error).status === 409 ? { email: 'Bu e-posta zaten kayıtlı.' } : undefined),
  });

  return (
    <AuthLayout title="Kayıt ol">
      <ErrorAlert error={submitError} />
      <form className="auth__form" onSubmit={handleSubmit} noValidate>
        <Field label="E-posta" name="email" type="email" autoComplete="email" placeholder="ornek@eposta.com" required
          value={values.email} error={errors.email} onChange={(e) => setValue('email', e.target.value)} />
        <PasswordField label="Parola" name="password" autoComplete="new-password" placeholder={`En az ${PASSWORD_MIN} karakter`} required
          value={values.password} error={errors.password} onChange={(e) => setValue('password', e.target.value)} />
        <PasswordField label="Parola (tekrar)" name="passwordConfirm" autoComplete="new-password" required
          value={values.passwordConfirm} error={errors.passwordConfirm} onChange={(e) => setValue('passwordConfirm', e.target.value)} />
        <RolePicker value={values.role} onChange={(role) => setValue('role', role)} />
        <Button type="submit" block busy={busy}>{busy ? 'Kaydediliyor…' : 'Kayıt ol'}</Button>
      </form>
      <p className="auth__switch">Hesabın var mı? <Link href={authLink('/login', from)}>Giriş yap</Link></p>
    </AuthLayout>
  );
}
