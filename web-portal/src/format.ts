/** Tutar kuruş cinsinden gelir; yalnızca gösterirken 100'e bölünür. */
export const formatPrice = (kurus: number, currency = 'TRY') =>
  new Intl.NumberFormat('tr-TR', { style: 'currency', currency }).format(kurus / 100);

export const formatDateTime = (iso: string) =>
  new Intl.DateTimeFormat('tr-TR', { dateStyle: 'long', timeStyle: 'short', timeZone: 'Europe/Istanbul' }).format(new Date(iso));
