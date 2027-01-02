'use client';

import type { Dayjs } from 'dayjs';
import Link from 'next/link';
import { useState, type FormEvent } from 'react';
import { api } from '../../../../../api/endpoints';
import { Alert } from '../../../../../components/Alert';
import { Button } from '../../../../../components/Button';
import { Card } from '../../../../../components/Card';
import { DateTimeField } from '../../../../../components/DateTimeField';
import { ErrorAlert } from '../../../../../components/ErrorAlert';
import { Field } from '../../../../../components/Field';
import { TextAreaField } from '../../../../../components/TextAreaField';
import { parseIstanbul } from '../../../../../format';
import { validateEvent, type EventFormErrors } from './validation';

// event-service daha uzununu kabul etmez.
const MAX_LENGTH = 255;

export function EventForm() {
  const [errors, setErrors] = useState<EventFormErrors>({});
  const [submitError, setSubmitError] = useState<unknown>(null);
  const [busy, setBusy] = useState(false);
  const [createdTitle, setCreatedTitle] = useState<string | null>(null);
  const [startsAt, setStartsAt] = useState<Dayjs | null>(null);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const data = new FormData(form);
    const text = (name: string) => String(data.get(name)).trim();
    const values = { title: text('title'), startsAt: startsAt?.format('YYYY-MM-DDTHH:mm') ?? '', venue: text('venue'), description: text('description') };

    const invalid = validateEvent(values);
    setErrors(invalid);
    setSubmitError(null);
    const firstInvalid = Object.keys(invalid)[0];
    if (firstInvalid) {
      (form.elements.namedItem(firstInvalid) as HTMLElement).focus();
      return;
    }

    setBusy(true);
    try {
      await api.createEvent({ ...values, startsAt: parseIstanbul(values.startsAt).toISOString() });
      setCreatedTitle(values.title);
      setStartsAt(null);
    } catch (error) {
      setSubmitError(error);
    } finally {
      setBusy(false);
    }
  }

  /** Alan düzeltilirken eski hatası görünmesin. */
  function clearError(event: FormEvent<HTMLFormElement>) {
    const { name } = event.target as HTMLInputElement;
    setErrors((current) => ({ ...current, [name]: undefined }));
  }

  if (createdTitle) {
    return (
      <Card className="card--form">
        <Alert>“{createdTitle}” oluşturuldu ve etkinlik listesinde yayında.</Alert>
        <div className="form__actions">
          <Link className="button button--primary" href="/">Etkinlik listesine git</Link>
          <Button variant="secondary" onClick={() => setCreatedTitle(null)}>Yeni etkinlik ekle</Button>
        </div>
      </Card>
    );
  }

  return (
    <Card className="card--form">
      <ErrorAlert error={submitError} />
      <form className="form" onSubmit={handleSubmit} onChange={clearError} noValidate>
        <Field label="Etkinlik adı" name="title" placeholder="Kordon Caz Gecesi" maxLength={MAX_LENGTH} required error={errors.title} />
        <div className="form__row">
          <DateTimeField
            label="Tarih ve saat"
            name="startsAt"
            value={startsAt}
            error={errors.startsAt}
            onChange={(value) => {
              setStartsAt(value);
              setErrors((current) => ({ ...current, startsAt: undefined }));
            }}
          />
          <Field label="Mekân" name="venue" placeholder="Kordon Sahnesi, İzmir" maxLength={MAX_LENGTH} required error={errors.venue} />
        </div>
        <TextAreaField label="Açıklama" name="description" placeholder="Açık hava caz konseri" rows={4} required error={errors.description} />
        <div className="form__actions">
          <Button type="submit" busy={busy}>{busy ? 'Oluşturuluyor…' : 'Etkinliği oluştur'}</Button>
        </div>
      </form>
    </Card>
  );
}
