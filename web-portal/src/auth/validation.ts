import type { Credentials } from '../api/types';

export type FieldErrors = Partial<Record<keyof Credentials | 'passwordConfirm', string>>;

// Sözleşmede parola kuralı yok; 72, BCrypt'in kullandığı bayt sınırıdır.
export const PASSWORD_MIN = 8;
export const PASSWORD_MAX_BYTES = 72;

const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

function emailError(email: string) {
  if (!email) return 'E-posta adresini yaz.';
  if (!EMAIL.test(email)) return 'Geçerli bir e-posta adresi yaz.';
}

/** Girişte parola kuralı uygulanmaz; yanlış parolayı sunucu söyler. */
export function validateLogin({ email, password }: Credentials): FieldErrors {
  return clean({ email: emailError(email), password: password ? undefined : 'Parolanı yaz.' });
}

export function validateRegister({ email, password, passwordConfirm }: Credentials & { passwordConfirm: string }): FieldErrors {
  let passwordError: string | undefined;
  if (!password) passwordError = 'Bir parola belirle.';
  else if (password.length < PASSWORD_MIN) passwordError = `Parola en az ${PASSWORD_MIN} karakter olmalı.`;
  else if (new TextEncoder().encode(password).length > PASSWORD_MAX_BYTES) passwordError = 'Parola çok uzun.';
  let confirmError: string | undefined;
  if (!passwordConfirm) confirmError = 'Parolanı tekrar yaz.';
  else if (passwordConfirm !== password) confirmError = 'Parolalar aynı değil.';
  return clean({ email: emailError(email), password: passwordError, passwordConfirm: confirmError });
}

/** Yalnızca hatalı alanlar kalır; boş nesne "geçerli" demektir. */
function clean(errors: FieldErrors): FieldErrors {
  return Object.fromEntries(Object.entries(errors).filter(([, message]) => message));
}
