/** Tutar kuruş cinsinden gelir; yalnızca gösterirken 100'e bölünür. */
export const formatPrice = (kurus: number, currency = 'TRY') =>
  new Intl.NumberFormat('tr-TR', { style: 'currency', currency }).format(kurus / 100);

export const formatDateTime = (iso: string) => {
  const date = new Date(iso);
  // Intl geçersiz tarihte hata fırlatır; tek bozuk kayıt sayfayı düşürmesin.
  if (Number.isNaN(date.getTime())) return '-';
  return new Intl.DateTimeFormat('tr-TR', { dateStyle: 'long', timeStyle: 'short', timeZone: 'Europe/Istanbul' }).format(date);
};

/** Kart üstündeki tarih rozeti: { day: '15', month: 'Oca' }; tarih okunamazsa null. */
export const dateBadge = (iso: string) => {
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return null;
  const part = (options: Intl.DateTimeFormatOptions) => new Intl.DateTimeFormat('tr-TR', { ...options, timeZone: 'Europe/Istanbul' }).format(date);
  return { day: part({ day: 'numeric' }), month: part({ month: 'short' }) };
};

/** datetime-local değerini (2027-01-15T20:00) İstanbul saati sayar; okunamazsa Invalid Date döner. Türkiye 2016'dan beri hep UTC+3. */
export const parseIstanbul = (local: string) => new Date(`${local}+03:00`);
