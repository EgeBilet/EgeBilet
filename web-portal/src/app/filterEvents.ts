import type { EventSummary } from '../api/types';

export const PERIODS = [
  { value: 'all', label: 'Tümü' },
  { value: 'week', label: 'Bu hafta' },
  { value: 'month', label: 'Bu ay' },
] as const;
export type Period = (typeof PERIODS)[number]['value'];

// Türkiye hep UTC+3: kaydırılmış tarihin UTC alanları İstanbul saatini verir.
const istanbul = (ms: number) => new Date(ms + 3 * 60 * 60_000);
const DAY = 24 * 60 * 60_000;

/** Haftanın pazartesisi; aynı haftadaki iki an aynı sayıyı verir. */
const weekOf = (date: Date) => Math.floor(date.getTime() / DAY) - ((date.getUTCDay() + 6) % 7);
const monthOf = (date: Date) => date.getUTCFullYear() * 12 + date.getUTCMonth();

const normalize = (text: string) => text.toLocaleLowerCase('tr-TR').trim();

/** "Bu hafta" ve "Bu ay" takvim haftası ve ayıdır; başlamış etkinlikler bu ikisinde gösterilmez. */
export function filterEvents(events: EventSummary[], query: string, period: Period, now = Date.now()) {
  const needle = normalize(query);
  const periodOf = period === 'week' ? weekOf : monthOf;
  return events.filter((event) => {
    if (needle && !normalize(`${event.title} ${event.venue}`).includes(needle)) return false;
    if (period === 'all') return true;
    const startsAt = Date.parse(event.startsAt);
    return startsAt >= now && periodOf(istanbul(startsAt)) === periodOf(istanbul(now));
  });
}
