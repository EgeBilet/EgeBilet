# EgeBilet mimari akış dokümanı

İş listesi: [is-listesi.md](is-listesi.md)

## Amaç ve kapsam

Hedef, tek bir satın alma akışını uçtan uca çalıştırmak.

- **Kapsamda:** kayıt/giriş, organizatörün etkinlik ve bilet türü eklemesi, etkinlik listesi, bilet seçme, test ödemesi, QR biletli e-posta (Mailpit).
- **Hata yolları:** bilet tükendi, ödeme başarısız, rezervasyon süresi doldu.
- **Şimdilik kapsam dışı:** etkinlik iptali/güncelleme, AI önerisi, meetup servisi, gelişmiş arama.

## Tasarım ilkeleri

Kararlar Sam Newman'ın *Building Microservices* (2. baskı, 2021) kavramlarına dayanır.

| Kavram | EgeBilet'te karşılığı |
| --- | --- |
| Bounded context ve aggregate | Her servis bir iş alanı; Sipariş ve Bilet durumlarını yalnızca sahibi değiştirir |
| Bilgi gizleme | Servisler yalnızca API ve mesajla konuşur, ortak veritabanı yok |
| Gevşek bağlılık, yüksek uyum | Birlikte değişen kurallar aynı serviste (stok, fiyat, rezervasyon: Ticket) |
| Asenkron ve olay temelli iletişim | Satın alma adımları Kafka üzerinden |
| Saga | Dağıtık transaction (2PC) yerine yerel işlemler ve telafi adımları |
| İnce API gateway | Yönlendirme ve kimlik doğrulama; iş kuralı yok |
| Güçlü sahiplik | Her servisin tek bir sorumlusu var |
| Dayanıklılık | Zaman aşımı, tekrar deneme, idempotent tüketici |

## Servis sınırları ve veri sahipliği

Her veri tek bir servise aittir; diğerleri onu API veya mesajla alır.

| Servis / alan | Sorumlu | Sahip olduğu veri | Yapmaz |
| --- | --- | --- | --- |
| identity-service | Berkay Uygur | Kullanıcı, rol, anahtarlar (JWKS) | Sipariş veya bilet bilgisi tutmaz |
| event-service | Muhsin Onur Kılınç | Etkinlik adı, tarih, mekân, açıklama | Stok ve fiyat tutmaz |
| ticket-service | Buket Uğurlu | Bilet türü, fiyat, stok, rezervasyon, bilet kodu | Ödeme ve e-posta bilmez |
| order-service | Ahmet Emre Harsa | Sipariş, saga durumu | Stok veya ödeme kuralı uygulamaz |
| payment-service | Kağan Eşbah | Ödeme kaydı, sağlayıcı referansı | Kart bilgisi saklamaz |
| notification-service | Eray Keskiner | Gönderim kaydı, e-posta şablonu | Bilet kodu üretmez, yalnızca QR olarak çizer |
| api-gateway, organizatör ekranları | Melisa Ronay Seven | Veri yok | İş kuralı içermez |
| web-portal | Vesile Çelik | Veri yok | Servisleri yalnızca gateway üzerinden çağırır |

Ticket, etkinliği `EventPublished` olayıyla öğrenir ve gereken alanların kopyasını tutar.

## Genel mimari

Düz çizgi senkron çağrı (e-posta SMTP, diğerleri HTTP), kesikli çizgi Kafka üzerinden asenkron mesajdır.

```mermaid
flowchart LR
    W[web-portal] --> G[api-gateway]
    G --> I[identity-service]
    G --> E[event-service]
    G --> T[ticket-service]
    G --> O[order-service]
    G --> P[payment-service]
    P --> S([Ödeme sağlayıcısı])
    E -.-> K{{Kafka}}
    T <-.-> K
    O <-.-> K
    P <-.-> K
    K -.-> N[notification-service]
    N --> M([E-posta: Mailpit])
```

Şemada sade kalsın diye çizilmeyenler:

- **Veritabanı:** gateway ve web-portal dışındaki her servisin kendi PostgreSQL veritabanı vardır.
- **Açık anahtar:** gateway ve token doğrulayan servisler, anahtarı identity-service'ten doğrudan alır (JWKS).
- **Webhook:** sağlayıcı ödeme sonucunu payment-service'e gateway üzerinden bildirir (`POST /payments/webhook`).

## Satın alma akışı (saga)

Akış, Order servisinin yönettiği (orchestrated) bir saga'dır.

```mermaid
sequenceDiagram
    participant W as Web
    participant O as Order
    participant T as Ticket
    participant P as Payment
    participant N as Notification
    W->>O: 1. POST /orders
    O->>T: 2. ReserveTicket
    T->>O: 3. TicketReserved
    O->>P: 4. CreatePayment
    W->>P: 5. Kartla öde (sağlayıcı sayfası)
    P->>O: 6. PaymentSucceeded
    O->>T: 7. ConfirmTicket
    T->>O: 8. TicketIssued
    O->>N: 9. OrderCompleted
    Note over N: QR biletli e-posta
```

Web ile servisler arasında API Gateway vardır; servisler arası mesajlar Kafka üzerinden gider.

### Sipariş durum tablosu

Order servisi yalnızca aşağıdaki geçişleri yapar. Tabloda olmayan her durum/mesaj ikilisi loglanır ve yok sayılır.

| Mevcut durum | Gelen mesaj | Gönderilen | Yeni durum |
| --- | --- | --- | --- |
| (yok) | `POST /orders` | `ReserveTicket` | `PENDING` |
| `PENDING` | `TicketReserved` | `CreatePayment` | `AWAITING_PAYMENT` |
| `PENDING` | `ReservationFailed` | - | `CANCELLED` |
| `PENDING` | `ReservationExpired` | - | `CANCELLED` |
| `AWAITING_PAYMENT` | `PaymentSucceeded` | `ConfirmTicket` | `PAID` |
| `AWAITING_PAYMENT` | `PaymentFailed` | `ReleaseTicket` | `CANCELLED` |
| `AWAITING_PAYMENT` | `ReservationExpired` | `CancelPayment` | `CANCELLED` |
| `PAID` | `TicketIssued` | `OrderCompleted` | `COMPLETED` |
| `PAID` | `ConfirmationFailed` | `RefundPayment` | `REFUND_PENDING` |
| `PAID` | `ReservationExpired` | - (`ConfirmTicket` cevabı beklenir) | `PAID` |
| `CANCELLED` | `PaymentSucceeded` | `RefundPayment` | `REFUND_PENDING` |
| `REFUND_PENDING` | `PaymentRefunded` | - | `REFUNDED` |

- **Geri alınamaz nokta:** ödeme alındıktan sonra önce ileri gidilir (tekrar denenir); bilet verilemiyorsa iade edilir.
- **Telafi adımları:** `ReleaseTicket` ve `RefundPayment`. İkisi de tekrar çağrılınca ek etki yaratmaz.
- **İade başarısız olursa:** Payment tekrar dener, sipariş `REFUND_PENDING` kalır.
- **Bilet durumu:** `AVAILABLE → RESERVED → SOLD`; bırakma veya süre dolmasıyla tekrar `AVAILABLE`.
- **Ödeme oturumunu kapatma:** `CancelPayment` gelince oturum Payment tarafında kapatılır ve session ucu `404` döner. Ödeme zaten alınmışsa bir şey yapmaz; `PaymentSucceeded` iade yolunu başlatır. `expiresAt` geçmiş bir `CreatePayment` için oturum açılmaz.
- **Ücretsiz bilet:** `CreatePayment.amount` 0 ise ödeme sayfası açılmaz; Payment hemen `PaymentSucceeded` gönderir.

### Takılan siparişler

Bir mesaj dead-letter'a düşerse sipariş ara durumda kalabilir. Order'daki `@Scheduled` görev dakikada bir bu siparişleri bulur. Bu geçişler durum tablosuna ektir; komutlar outbox ile gönderilir.

| Durum | Ne zaman takılmış sayılır | Gönderilen | Yeni durum |
| --- | --- | --- | --- |
| `PENDING` | 2 dakikadır değişmedi | `ReleaseTicket` | `CANCELLED` (`reason`: `TIMEOUT`) |
| `AWAITING_PAYMENT` | `expiresAt` üzerinden 2 dakika geçti | `ReleaseTicket`, `CancelPayment` | `CANCELLED` (`reason`: `RESERVATION_EXPIRED`) |
| `PAID` | son komuttan bu yana 1 dakika geçti | `ConfirmTicket` (yeniden) | `PAID` |
| `REFUND_PENDING` | son komuttan bu yana 1 dakika geçti | `RefundPayment` (yeniden) | `REFUND_PENDING` |

Yeniden gönderim sonuç gelene kadar sürer; 5 denemeden sonra `WARN` logu yazılır.

### Komutların tekrarlanması

Yeniden gönderilen komut yeni bir `messageId` taşır, bu yüzden tüketiciler komutları `orderId` üzerinden de tekilleştirir. Tekrar gelen komut ikinci bir etki yaratmaz, ilk sonucun olayını yeniden yayınlar (`ReleaseTicket` ve `CancelPayment` olay üretmez).

| Komut | Tekrar gelirse |
| --- | --- |
| `ReserveTicket` | Aynı `TicketReserved` veya `ReservationFailed` |
| `ConfirmTicket` | Aynı bilet kodlarıyla `TicketIssued`; rezervasyon düşmüşse `ConfirmationFailed` |
| `CreatePayment` | İkinci oturum açılmaz |
| `RefundPayment` | İkinci iade yapılmaz, `PaymentRefunded` yeniden gönderilir |
| `ReleaseTicket`, `CancelPayment` | Hiçbir şey yapılmaz |

### Eşzamanlı güncelleme

`ticket.events` ve `payment.events` arasında sıra garantisi yoktur.

- **Order:** sipariş satırında iyimser kilit (`@Version`). Çakışan mesaj tekrar denenir ve güncel duruma göre işlenir; takılan sipariş görevi de aynı kurala uyar.
- **Ticket:** onay, bırakma ve süre dolması rezervasyonu koşullu günceller (`WHERE status = 'RESERVED'`); yalnızca biri kazanır.

**Ödünleşim:** Newman, saga birden fazla ekibe yayıldığında choreography'yi tercih eder. Biz akışı tek yerden okuyup kolay hata ayıklayabilmek için orchestration seçiyoruz. Risk, iş kurallarının Order'da toplanmasıdır; bu yüzden Order yalnızca sırayı yönetir.

## Mesaj sözleşmeleri (asenkron)

Servisler arasında senkron iş çağrısı yoktur (JWKS anahtarının alınması dışında); gereken veri mesajın içinde taşınır.

| Mesaj | Üreten → tüketen | Temel alanlar |
| --- | --- | --- |
| `EventPublished` | Event → Ticket | eventId, organizerId, title, startsAt |
| `ReserveTicket` | Order → Ticket | orderId, userId, ticketTypeId, quantity |
| `TicketReserved` | Ticket → Order | orderId, amount, currency, eventTitle, expiresAt |
| `ReservationFailed` | Ticket → Order | orderId, reason |
| `CreatePayment` | Order → Payment | orderId, userId, amount, currency, expiresAt |
| `CancelPayment` | Order → Payment | orderId |
| `PaymentSucceeded` | Payment → Order | orderId, paymentId |
| `PaymentFailed` | Payment → Order | orderId, reason |
| `ConfirmTicket` / `ReleaseTicket` | Order → Ticket | orderId |
| `TicketIssued` | Ticket → Order | orderId, ticketCodes |
| `ConfirmationFailed` | Ticket → Order | orderId, reason |
| `ReservationExpired` | Ticket → Order | orderId |
| `RefundPayment` | Order → Payment | orderId, paymentId |
| `PaymentRefunded` | Payment → Order | orderId, paymentId |
| `OrderCompleted` | Order → Notification | orderId, email, eventTitle, ticketCodes |

- **Zarf:** `messageId`, `correlationId` (= orderId; `EventPublished` için eventId), `type`, `version`, `occurredAt`, `payload`.
- **Anahtar:** correlationId. Tüketiciler tanımadığı alanları yok sayar.
- **Topic'ler:** `event.events`, `ticket.commands`, `ticket.events`, `payment.commands`, `payment.events`, `order.events`.

## REST sözleşmeleri (senkron)

Tüm uçlar gateway üzerinden ve `/api/v1` öneki ile çağrılır.

| Uç | Servis | Yetki | İstek | Başarılı yanıt | Hatalar |
| --- | --- | --- | --- | --- | --- |
| `POST /auth/register` | Identity | açık | email, password, role | `201` userId | `400`, `409` |
| `POST /auth/login` | Identity | açık | email, password | `200` accessToken, expiresIn | `401` |
| `GET /events` | Event | açık | - | `200` [id, title, startsAt, venue] | - |
| `GET /events/{id}` | Event | açık | - | `200` id, title, startsAt, venue, description | `404` |
| `POST /events` | Event | `ORGANIZER` | title, startsAt, venue, description | `201` id | `400`, `401`, `403` |
| `GET /events/{id}/ticket-types` | Ticket | açık | - | `200` [id, name, price, currency, available] | `404` |
| `POST /events/{id}/ticket-types` | Ticket | etkinliğin organizatörü | name, price, currency, quantity | `201` id | `400`, `403`, `404` |
| `POST /orders` | Order | `USER` | ticketTypeId, quantity; `Idempotency-Key` başlığı | `202` orderId, status | `400`, `401` |
| `GET /orders/{id}` | Order | sipariş sahibi | - | `200` orderId, status, reason, amount, currency, eventTitle, expiresAt | `403`, `404` |
| `GET /payments/{orderId}/session` | Payment | sipariş sahibi | - | `200` paymentUrl | `403`, `404` (henüz hazır değil veya kapatıldı) |
| `POST /payments/webhook` | Payment | sağlayıcı imzası | sağlayıcıya özgü | `200` | `400` |
| `GET /tickets/me` | Ticket | `USER` | - | `200` [ticketCode, eventTitle, ticketType] | `401` |

- **Ortak hatalar:** token isteyen her uç `401`; ilgili servis kapalıysa veya zamanında yanıt vermezse her uç gateway'den `503` dönebilir. Tabloda tekrar yazılmaz.
- **Asenkron davranış:** `POST /orders` hemen döner; web `GET /orders/{id}` ucunu 2 saniyede bir sorgular.
- **Gecikme:** yeni etkinlik Ticket'a birkaç saniye sonra ulaşır; o sırada bilet türü uçları `404` dönebilir.

### Hata gövdesi

Gateway dahil her servis aynı gövdeyi döner:

```json
{ "code": "EVENT_NOT_FOUND", "message": "Etkinlik bulunamadı.", "correlationId": "7f0c..." }
```

- **`code`:** büyük harfli sabit; istemci buna göre karar verir. Liste [ekip rehberinde](ekip-rehberi.md#uçlar); yeni kod önce oraya eklenir.
- **`message`:** kullanıcıya gösterilebilecek Türkçe metin; değişebilir, istemci buna göre karar vermez.
- **`correlationId`:** hatayı üreten servis üretir. `500` ve `503` için aynı değer loga da yazılır. Mesaj zarfındaki `correlationId` (= orderId) ile aynı şey değildir.
- Gateway, servisten gelen hata yanıtını değiştirmeden iletir.

### OpenAPI

Yukarıdaki tablo sözleşmedir. OpenAPI elle yazılmaz, her servis kendi kodundan üretir (`springdoc-openapi-starter-webmvc-ui`); sahibi o servisin sorumlusudur.

| Adres (servisin kendi portunda) | İçerik |
| --- | --- |
| `/v3/api-docs` | OpenAPI dosyası (JSON) |
| `/swagger-ui.html` | Deneme arayüzü |

- İki adres token istemez ve gateway üzerinden açılmaz. Örnek: <http://localhost:8082/swagger-ui.html>
- Üretilen dosya tabloyla çelişirse kod düzeltilir. Sözleşme değişecekse önce tablo güncellenir.

## Veri biçimleri

REST ve mesajlarda aynı biçim kullanılır.

| Alan | Biçim | Örnek |
| --- | --- | --- |
| `price`, `amount` | Kuruş cinsinden tam sayı (Java `long`), ondalık yok; `price` birim fiyat, `amount` sipariş toplamı | 150,50 TL → `15050` |
| `currency` | ISO 4217 kodu; ilk sürümde yalnızca `TRY` | `"TRY"` |
| `startsAt`, `expiresAt`, `occurredAt` | ISO-8601, UTC, sonda `Z` (Java `Instant`) | `"2027-01-15T17:00:00Z"` |
| `quantity` | 1 ile 10 arasında tam sayı; dışındaysa `400` | `2` |

- Web fiyatı yalnızca gösterirken 100'e böler (`Intl.NumberFormat`); tarihi `Europe/Istanbul` ile gösterir, formdan alınan tarihi UTC'ye çevirir.
- Sağlayıcı farklı biçim isterse dönüşümü yalnızca Payment yapar.

## Sipariş nedeni (`reason`)

`GET /orders/{id}` yanıtındaki `reason`, sipariş neden olumlu bitmediğini söyler. `status` ne olduğunu, `reason` nedenini anlatır.

| `reason` | Ne zaman yazılır | Web'de gösterilen |
| --- | --- | --- |
| `null` | İşlem sürüyor veya başarılı | - |
| `SOLD_OUT` | `ReservationFailed`, stok yok | Biletler tükendi |
| `TICKET_TYPE_NOT_FOUND` | `ReservationFailed`, bilet türü yok | Bilet türü bulunamadı |
| `PAYMENT_FAILED` | `PaymentFailed` | Ödeme alınamadı, tekrar deneyin |
| `RESERVATION_EXPIRED` | `ReservationExpired` | Ödeme süresi doldu |
| `TIMEOUT` | Sipariş `PENDING` durumunda takıldı | İşlem tamamlanamadı, tekrar deneyin |
| `TICKET_UNAVAILABLE` | `ConfirmationFailed` | Bilet verilemedi, ücret iade ediliyor |

- `reason` ilk yazıldığı gibi kalır; sonraki mesaj değiştirmez. Süre dolduktan sonra gelen ödemede sipariş `REFUND_PENDING`, neden `RESERVATION_EXPIRED` olur.
- `ReservationFailed.reason` yalnızca `SOLD_OUT` veya `TICKET_TYPE_NOT_FOUND` değerini taşır.

## Mesaj güvenilirliği

### Outbox

**Sorun:** servis önce veritabanına yazar, sonra Kafka'ya gönderir. Arada çökerse ya da Kafka kapalıysa kayıt vardır ama mesaj yoktur; sipariş ilerlemez.

**Çözüm:** mesaj, iş değişikliğiyle aynı veritabanı işleminde `outbox` tablosuna yazılır; ayrı bir görev Kafka'ya gönderir. Order, Ticket, Payment ve Event uygular.

| Sütun | Açıklama |
| --- | --- |
| `id` | Artan sıra numarası |
| `message_id` | Zarftaki `messageId`; tekrar gönderimde değişmez |
| `topic`, `message_key` | Hedef topic ve `correlationId` |
| `payload` | Zarfın JSON hali |
| `created_at`, `sent_at` | `sent_at` boşsa henüz gönderilmedi |

1. İş kodu durumu günceller ve `outbox` satırını aynı `@Transactional` içinde ekler.
2. `@Scheduled` görev saniyede bir, gönderilmemiş satırları `id` sırasıyla alır (`FOR UPDATE SKIP LOCKED`).
3. Kafka onayı gelince `sent_at` yazılır. Gönderim hata verirse sıra bozulmasın diye görev o turda durur.

Teslim "en az bir kez"dir: aynı mesaj iki kez gidebilir, tüketiciler `messageId` ile eler.

Tüketici tarafında `messageId` kaydı, durum değişikliği ve yeni `outbox` satırı **aynı veritabanı işleminde** yazılır.

### İşlenemeyen mesaj

| Durum | Davranış |
| --- | --- |
| Geçici hata (veritabanı, ağ) | İlk denemeden sonra 3 tekrar: 1, 2, 4 saniye |
| Bozuk JSON veya zorunlu alan eksik | Tekrar denenmez, doğrudan dead-letter |
| Tekrarlar tükendi | Mesaj `<topic>.dlt` topic'ine yazılır, `ERROR` logu `correlationId` içerir |
| İş kuralı sonucu (stok yok, ödeme reddi) | Hata değildir; ilgili olay yayınlanır |

- Spring Kafka'da `DefaultErrorHandler`, `DeadLetterPublishingRecoverer` ve `ErrorHandlingDeserializer` yeterlidir; `.dlt` adı açıkça yapılandırılır.
- Dead-letter mesajı elle incelenir ve aynı `messageId` ile asıl topic'e geri yazılır. Ek yönetim ekranı kapsam dışı.

## Web akışında dayanıklılık

| Durum | Davranış |
| --- | --- |
| Çift tıklama veya isteğin tekrarlanması | Buton kapatılır; web her satın alma denemesi için bir `Idempotency-Key` gönderir, Order aynı kullanıcı ve anahtar için aynı siparişi döner |
| Sayfa yenilenir veya kapatılıp açılır | `orderId` adrestedir (`/orders/{id}`); ekran durumu sunucudan yeniden okur |
| Sağlayıcı sayfasına gidip dönme | Başarı ve iptal adresi `/orders/{id}`; dönüş ödeme kanıtı değildir, sonuç durumdan okunur |
| Sağlayıcıdan ödemeden dönülür | `AWAITING_PAYMENT` sürerken "Ödemeye devam et" gösterilir |
| Ödeme oturumu henüz hazır değil | Session ucu yalnızca `AWAITING_PAYMENT` iken çağrılır; `404` gelirse tekrar denenir |
| Geri sayım sıfırlanır | Web kendi karar vermez; düğmeyi kapatır ve durum değişene kadar sorgular |
| `PENDING` veya `PAID` 60 saniyeyi aşar | Sorgu aralığı 10 saniyeye çıkar, "işlem sürüyor" gösterilir |
| Token süresi dolar (`401`) | Girişe gidilir, sonra aynı sipariş adresine dönülür |
| Sağlayıcıdan dönüşte oturum | Token `sessionStorage` içinde tutulur; yalnızca bellekte tutulursa yönlendirmede kaybolur |

## Güvenlik

- Identity, RS256 imzalı access token üretir; 1 saat geçerli, refresh token yok.
- Token alanları: `sub` (userId), `email`, `role` (`USER` veya `ORGANIZER`).
- Rol kayıt sırasında seçilir.
- Gateway ve her servis token'ı JWKS ile doğrular; sahiplik kontrolünü servis yapar.
- Webhook JWT yerine sağlayıcı imzasıyla doğrulanır. Sağlayıcı `localhost` adresine istek atamaz; yerelde bir tünel kullanılır.
- Kart bilgisi yalnızca sağlayıcının sayfasında girilir. Anahtarlar repoya yazılmaz.

## Hata senaryoları ve dayanıklılık

| Durum | Davranış | Sipariş sonucu |
| --- | --- | --- |
| Stok yok | `ReservationFailed` | `CANCELLED` |
| Ödeme başarısız | `ReleaseTicket` | `CANCELLED` |
| `TicketReserved` işlenemedi, süre doldu | Ticket stoğu geri alır, `ReservationExpired` | `CANCELLED` |
| 10 dakikada ödeme yok | Ticket stoğu geri alır, `ReservationExpired` | `CANCELLED` |
| Ödeme geldi, rezervasyon düşmüş | `ConfirmationFailed` veya iptal sonrası `PaymentSucceeded`, ardından `RefundPayment` | `REFUNDED` |
| Notification kapalı | Mesaj Kafka'da bekler, sonra gönderilir | `COMPLETED` |

- **Idempotency:** her tüketici işlediği `messageId` değerini saklar; komutlar ayrıca `orderId` ile tekilleştirilir.
- **Zaman aşımı ve tekrar:** dış ödeme çağrısında zaman aşımı ve sınırlı tekrar deneme.
- **İzleme:** loglarda `correlationId`.

## Figma ekranları

| Ekran | Çağırdığı uçlar | Çizilecek haller |
| --- | --- | --- |
| Giriş / kayıt | `/auth/login`, `/auth/register` | hatalı parola, kayıtlı e-posta |
| Etkinlik listesi | `GET /events` | yükleniyor, boş |
| Etkinlik detayı ve bilet seçimi | `GET /events/{id}`, `GET /events/{id}/ticket-types`, `POST /orders` | tükendi, hazırlanıyor |
| Ödeme | `GET /orders/{id}`, `GET /payments/{orderId}/session` | kalan süre, süre doldu |
| Sipariş sonucu | `GET /orders/{id}` | işleniyor, başarılı, başarısız, iade |
| Biletlerim (QR) | `GET /tickets/me` | boş |
| Organizatör: etkinlik ekleme | `POST /events` | doğrulama hatası |
| Organizatör: bilet türü ekleme | `POST /events/{id}/ticket-types` | etkinlik henüz hazır değil |

## Kararlar

- Rezervasyon süresi 10 dakikadır.
- Bir siparişte tek bilet türü vardır.
- Ödeme sağlayıcısı iyzico'dur (sandbox, ödeme formu). Geliştirme ve demoda `fake` profiliyle sahte sağlayıcı kullanılır.
  - **Gerekçe:** Türkiye'deki işletmelere ve TL'ye uygundur, belgeleri Türkçedir. Stripe Türkiye'de standart işletme hesabı sunmaz.
  - **Oturum kapatma:** iyzico belgelerinde açık ödeme formunu kapatan bir işlem bulunamadı. `CancelPayment` gelince oturum Payment tarafında kapatılır (session ucu `404`); form açık kaldığı için gelebilecek geç ödeme iade edilir.
  - **Alıcı bilgisi:** iyzico ad, kimlik no ve adres ister. Sandbox'ta sabit test bilgisi gönderilir, `CreatePayment` değişmez. Gerçek satışta bu bilgilerin kullanıcıdan alınması gerekir.
- Outbox kullanılır (MSG-02).
- `PaymentFailed` yalnızca ödeme oturumu kesin olarak başarısız olduğunda veya kapandığında gönderilir; reddedilen tek kart denemesi için gönderilmez.
- Order, `POST /orders` sırasında token'daki `email` değerini siparişe kaydeder; `OrderCompleted.email` buradan gelir. İade için `paymentId` de saklanır.
- Redis kullanılmaz; ihtiyaç çıkarsa eklenir.
