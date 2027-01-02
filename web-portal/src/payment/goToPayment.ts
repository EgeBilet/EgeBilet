/** Sağlayıcının ödeme sayfasına gider. Yalnızca http(s) adresi kabul edilir; değilse false döner. */
export function goToPayment(paymentUrl: string) {
  let url: URL;
  try {
    url = new URL(paymentUrl, window.location.origin);
  } catch {
    return false;
  }
  if (url.protocol !== 'https:' && url.protocol !== 'http:') return false;
  window.location.assign(url.href);
  return true;
}
