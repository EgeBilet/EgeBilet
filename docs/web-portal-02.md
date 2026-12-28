# Web portal (WEB-02)

EgeBilet'in web arayüzü `web-portal` klasöründedir: Next.js (App Router), React ve TypeScript.
Sözleşmeler: [mimari-akis.md](mimari-akis.md). İş listesi: [is-listesi.md](is-listesi.md).

## Çalıştırma

Gereken: Node.js 22.12 veya üstü (`node -v`). Komutlar depo kökünde değil, `web-portal` içinde çalıştırılır.

```bash
cd web-portal
npm install
npm run dev
```

Tarayıcıda <http://localhost:3000> açılır. Durdurmak için terminalde `Ctrl+C`.
Geliştirmede mock servis açıktır; **kayıt ve giriş gerçek API'ye gider**, gateway ve identity-service açık olmalıdır ([web-portal-03.md](web-portal-03.md#yerelde-çalıştırma)).
Backend olmadan çalışmak için `web-portal/.env.local` içine `NEXT_PUBLIC_AUTH_SOURCE=mock` yazın.

| Komut | İşi |
| --- | --- |
| `npm run dev` | Geliştirme sunucusu |
| `npm test` | Birim ve bileşen testleri (Vitest, Testing Library) |
| `npm run lint` | Kod denetimi (oxlint; ayarı `.oxlintrc.json`) |
| `npm run typecheck` | Tip kontrolü (ilk kez `dev` veya `build` çalıştıktan sonra) |
| `npm run build` | Üretim derlemesi |
| `npm start` | Derlenen uygulamayı çalıştırır (mock kapalıdır, gateway gerekir) |

### Mock hesapları

`NEXT_PUBLIC_AUTH_SOURCE=mock` iken geçerlidir.

| Rol | E-posta | Parola |
| --- | --- | --- |
| Kullanıcı | `user@egebilet.test` | `mock-parola` |
| Organizatör | `organizator@egebilet.test` | `mock-parola` |

### Gerçek gateway ile çalıştırma

`web-portal/.env.local` dosyasını oluşturup sunucuyu yeniden başlatın:

```bash
NEXT_PUBLIC_USE_MOCKS=false
GATEWAY_URL=http://localhost:8080
```

`/api/...` istekleri `GATEWAY_URL` adresine iletilir. Tüm ayarlar `web-portal/.env.example` içindedir.

## Klasör yapısı

| Yol | İçerik |
| --- | --- |
| `src/app` | Sayfalar ve yönlendirme |
| `src/api` | İstemci, uçlar, tipler, ortak hata, `poll` / `usePolling` |
| `src/auth` | Token, oturum, korumalı sayfa, dönüş adresi |
| `src/components` | Buton, form alanı, uyarı, kart, üst menü, alt bilgi, dalga arka planı |
| `src/styles` | Renk ve yazı tipi değişkenleri |
| `src/mocks` | MSW mock servisi |
| `src/test` | Birim ve bileşen testleri |

`public/mockServiceWorker.js` MSW tarafından üretilir, elle değiştirilmez.

## Sayfalar

| Adres | Yetki | Durum |
| --- | --- | --- |
| `/` | açık | Etkinlik listesi, arama ve tarih filtresi (WEB-04) |
| `/events/{id}` | açık | Detay ve bilet türleri (WEB-04); [backend bekleyenler](#backend-gelince-güncellenecekler-web-04) |
| `/login` | açık | Hazır, API'ye bağlı ([web-portal-03.md](web-portal-03.md)) |
| `/register` | açık | Hazır, API'ye bağlı ([web-portal-03.md](web-portal-03.md)) |
| `/orders/{id}` | `USER` | WEB-05 (ödeme ve sonuç aynı adres) |
| `/tickets` | `USER` | WEB-06 |
| `/organizer/events/new` | `ORGANIZER` | Hazır |
| `/organizer/events/{id}/ticket-types` | `ORGANIZER` | ORG-02 |

## Backend gelince güncellenecekler (WEB-04)

Bilet türü uçları (TCK-03) hazır olmadan sözleşmeye göre yazıldı; gerçek ticket-service ile denenmedi.

Bilet isteği `404`, `5xx` veya ağ hatasında 3 saniye arayla en çok 5 kez yeniden denenir. Sonra istek durur ve "Tekrar dene" butonu çıkar (`src/app/events/[eventId]/TicketPanel.tsx`).

TCK-03 birleşince:

- [ ] Bilet türleri, fiyat ve kalan adet gerçek serviste doğrulanır.
- [ ] Tükendi hali gerçek serviste denenir.
- [ ] Yeni etkinlikte "hazırlanıyor" halinin süresine bakılır; 15 saniye yetmiyorsa deneme sınırı artırılır.
- [ ] "Satın al" butonu sipariş ucuna bağlanır (WEB-05, ORD-02 gerekir).

## Yeni ekran yazarken

- **Sayfa:** `src/app` altında klasör açıp `page.tsx` ekleyin. Girişe bağlı sayfalar `(user)` veya `(organizer)` grubuna konur.
- **İstek:** `fetch` yerine `src/api/endpoints.ts` içindeki `api` nesnesini kullanın.
- **Hata:** `<ErrorAlert error={error} />` ortak hata gövdesini gösterir.
- **Tekrar eden sorgu:** örneğin sipariş durumu için:

```tsx
const { data, error } = usePolling(`order:${id}`, (signal) => api.getOrder(id, signal), {
  interval: (order) => (['COMPLETED', 'CANCELLED', 'REFUNDED'].includes(order.status) ? null : 2000),
});
```

- **Tutar ve tarih:** `src/format.ts` içindeki `formatPrice` ve `formatDateTime`.
- **Renkler:** `src/styles/variables.css`. Limon yalnızca dolgu olarak ya da lacivert üstünde kullanılır.

## Oturum davranışı

- Token `sessionStorage` içinde tutulur; ödeme sağlayıcısından dönüşte kaybolmaz.
- `401` gelince giriş sayfasına gidilir, girişten sonra önceki adrese dönülür.
- Token süresi dolunca oturum sayfa açıkken de kapanır.
- Dönüş adresi yalnızca bu sitedeki, giriş/kayıt dışındaki sayfalar olabilir.
- Rol kontrolü ekranı düzenlemek içindir; asıl yetki kontrolü sunucudadır.

## Mock senaryoları

Sipariş 2 saniyede `AWAITING_PAYMENT` olur; ödeme adresi alındıktan 5 saniye sonra `COMPLETED`.
Adet 10 ödeme başarısız, `t-3` bilet türü tükendi senaryosudur.
Mock verisi sekme kapanana kadar saklanır. Satın alma ekranları henüz olmadığı için bu senaryolar WEB-05'te kullanılacak.
