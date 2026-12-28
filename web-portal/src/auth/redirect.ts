export const loginPath = (from: string) => `/login?from=${encodeURIComponent(from)}`;

/** Adres çubuğundan gelen dönüş adresi yalnızca bu sitedeyse kullanılır (açık yönlendirme olmasın). */
export function safeReturnPath(from: string | null, origin: string) {
  if (!from) return '/';
  const url = new URL(from, origin);
  return url.origin === origin ? url.pathname + url.search : '/';
}
