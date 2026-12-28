export const loginPath = (from: string) => `/login?from=${encodeURIComponent(from)}`;

/** Giriş ve kayıt ekranları arasında geçerken dönüş adresi korunur. */
export const authLink = (path: '/login' | '/register', from: string | null) =>
  from ? `${path}?from=${encodeURIComponent(from)}` : path;

const AUTH_PAGES = ['/login', '/register'];

/**
 * Adres çubuğundan gelen dönüş adresi yalnızca bu sitedeyse kullanılır (açık yönlendirme olmasın).
 * Giriş/kayıt sayfalarına dönülmez: form aynı sayfada kilitli kalırdı.
 */
export function safeReturnPath(from: string | null, origin: string) {
  if (!from) return '/';
  try {
    const url = new URL(from, origin);
    // "/.//baska.site" aynı origin'e çözülür ama yolu "//baska.site" olur; tarayıcı bunu dış adres sayar.
    if (url.origin !== origin || url.pathname.startsWith('//')) return '/';
    if (AUTH_PAGES.includes(url.pathname.replace(/\/+$/, ''))) return '/';
    return url.pathname + url.search;
  } catch {
    return '/';
  }
}
