'use client';

import { useRef, useState, type FormEvent } from 'react';
import type { Credentials } from '../api/types';
import type { FieldErrors } from './validation';

interface Options<T extends Credentials> {
  initial: T;
  validate: (values: T) => FieldErrors;
  onSubmit: (values: T) => Promise<void>;
  /** Sunucu hatasını bir alanın altında göstermek için; undefined dönerse hata formun üstünde kalır. */
  fieldErrorsFrom?: (error: unknown) => FieldErrors | undefined;
}

/** Giriş ve kayıt formlarının ortak akışı: doğrula, gönder, hatayı göster, çift gönderimi engelle. */
export function useAuthForm<T extends Credentials>({ initial, validate, onSubmit, fieldErrorsFrom }: Options<T>) {
  const [values, setValues] = useState(initial);
  const [errors, setErrors] = useState<FieldErrors>({});
  const [submitError, setSubmitError] = useState<unknown>(null);
  const [busy, setBusy] = useState(false);
  // State bir sonraki çizimde güncellenir; ref aynı anda gelen ikinci gönderimi de keser.
  const sending = useRef(false);

  function setValue<K extends keyof T & string>(name: K, value: T[K]) {
    setValues((current) => ({ ...current, [name]: value }));
    setErrors((current) => ({ ...current, [name]: undefined }));
  }

  function showFieldErrors(form: HTMLFormElement, next: FieldErrors) {
    setErrors(next);
    const first = Object.keys(next)[0];
    if (first) (form.elements.namedItem(first) as HTMLElement | null)?.focus();
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (sending.current) return;
    const form = event.currentTarget;
    const input = { ...values, email: values.email.trim() };
    const invalid = validate(input);
    showFieldErrors(form, invalid);
    setSubmitError(null);
    if (Object.keys(invalid).length) return;

    sending.current = true;
    setBusy(true);
    try {
      // Başarılıysa sayfa değişir; buton kapalı kalır.
      await onSubmit(input);
    } catch (error) {
      const fields = fieldErrorsFrom?.(error);
      if (fields) showFieldErrors(form, fields);
      else setSubmitError(error);
      sending.current = false;
      setBusy(false);
    }
  }

  return { values, errors, submitError, busy, setValue, handleSubmit };
}
