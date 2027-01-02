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
| `/orders/{id}` | `USER` | Sipariş, ödeme ve sonuç aynı adres (WEB-05); mock ile hazır, [backend bekleyenler](#backend-gelince-güncellenecekler-web-05) |
| `/tickets` | `USER` | WEB-06 |
| `/organizer/events` | `ORGANIZER` | Henüz yapılmadı, yer tutucu (ORG-03) |
| `/organizer/events/new` | `ORGANIZER` | Hazır |
| `/organizer/events/{id}/ticket-types` | `ORGANIZER` | ORG-02 |

## Backend gelince güncellenecekler (WEB-04)

Bilet türü uçları (TCK-03) hazır olmadan sözleşmeye göre yazıldı; gerçek ticket-service ile denenmedi.

Bilet isteği `404`, `5xx` veya ağ hatasında 3 saniye arayla en çok 5 kez yeniden denenir. Sonra istek durur ve "Tekrar dene" butonu çıkar (`src/app/events/[eventId]/TicketPanel.tsx`).

TCK-03 birleşince:

- [ ] Bilet türleri, fiyat ve kalan adet gerçek serviste doğrulanır.
- [ ] Tükendi hali gerçek serviste denenir.
- [ ] Yeni etkinlikte "hazırlanıyor" halinin süresine bakılır; 15 saniye yetmiyorsa deneme sınırı artırılır.
- [x] "Satın al" butonu sipariş ucuna bağlandı (WEB-05; gerçek order-service ile denenmedi).

## Backend gelince güncellenecekler (WEB-05)

Satın alma, ödeme ve sonuç ekranları order-service (ORD-02) ve payment-service (PAY-03) `main`'de yokken sözleşmeye göre yazıldı; yalnızca mock ile denendi.

Ekranlar uçları `src/api/endpoints.ts` üzerinden çağırır; gerçek servise geçmek için kod değil ayar değişir: `web-portal/.env.local` içinde `NEXT_PUBLIC_USE_MOCKS=false`. Bu ayar tüm uçları birlikte gerçek gateway'e yönlendirir.

Kuralların yeri:

| Kural | Dosya |
| --- | --- |
| Sorgu aralığı, duran durumlar, `reason` metinleri | `src/app/(user)/orders/[orderId]/orderRules.ts` |
| Ödeme oturumu, yeniden deneme, geri sayım | `src/app/(user)/orders/[orderId]/PaymentBox.tsx` |
| `Idempotency-Key`, satın al butonu | `src/app/events/[eventId]/TicketPanel.tsx` |

Servisler birleşince:

- [ ] `POST /orders` `202` ve aynı `Idempotency-Key` ile aynı siparişin döndüğü doğrulanır.
- [ ] `GET /orders/{id}` alanları doğrulanır; `PENDING` iken `amount`, `eventTitle`, `expiresAt` boş (`null`) beklenir.
- [ ] Başkasının siparişi `403`, olmayan sipariş `404` dönüyor mu bakılır.
- [ ] Ödeme oturumu hazır değilken `404` döndüğü ve 5 denemenin (yaklaşık 10 saniye) yettiği doğrulanır.
- [ ] **Sahte sağlayıcı web'e dönmüyor** (Kağan): ödeme sonrası kendi sayfasında kalıyor; sözleşme `/orders/{id}` adresine dönülmesini ister.
- [ ] **iyzico dönüşü denenir:** dönüş adresine `POST` gelebilir; Next sayfasının bunu karşıladığı sandbox'ta doğrulanır.
- [ ] Başarısız, süre doldu ve iade halleri gerçek akışta denenir.

Bilinen sınır: sorgu `CANCELLED` durumunda durur. Süre dolduktan sonra ödeme alınırsa iade, ancak "Durumu yenile" veya sayfa yenilemeyle görünür.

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

Sipariş 2 saniyede `AWAITING_PAYMENT` olur; "Ödemeye devam et" sonrası 5 saniyede `COMPLETED`.

| Deneme | Sonuç |
| --- | --- |
| Adet 10 | Ödeme başarısız |
| Adet 9 | Bilet verilemez: `PAID` → `REFUND_PENDING` → `REFUNDED` |
| Adet 8 | 70 saniye `PENDING` ("işlem sürüyor"), sonra `TIMEOUT` |
| `t-3` bilet türü | Tükendi (buton kapalı) |
| 10 dakika ödememek | Süre doldu |

Mock verisi sekme kapanana kadar saklanır. Satın almayı mock ile denemek için `web-portal/.env.local` içinde `NEXT_PUBLIC_USE_MOCKS=true` ve `NEXT_PUBLIC_AUTH_SOURCE=mock` olmalıdır.
