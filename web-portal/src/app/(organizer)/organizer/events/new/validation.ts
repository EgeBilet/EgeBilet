import type { NewEvent } from '../../../../../api/types';
import { parseIstanbul } from '../../../../../format';

export type EventFormErrors = Partial<Record<keyof NewEvent, string>>;

/** startsAt, formdaki yerel saattir (2027-01-15T20:00). Boş nesne "geçerli" demektir. */
export function validateEvent({ title, startsAt, venue, description }: NewEvent, now = Date.now()): EventFormErrors {
  const errors: EventFormErrors = {};
  const startTime = parseIstanbul(startsAt).getTime();
  if (!title) errors.title = 'Etkinlik adını yaz.';
  if (!startsAt) errors.startsAt = 'Tarih ve saat seç.';
  else if (Number.isNaN(startTime)) errors.startsAt = 'Geçerli bir tarih seç.';
  else if (startTime <= now) errors.startsAt = 'Geçmiş bir tarih seçilemez.';
  if (!venue) errors.venue = 'Mekânı yaz.';
  if (!description) errors.description = 'Kısa bir açıklama yaz.';
  return errors;
}
