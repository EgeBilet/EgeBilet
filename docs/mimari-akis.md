# EgeBilet mimari akış dokümanı

Tarih: 24 Aralık 2026 · İş listesi: [is-listesi.md](is-listesi.md)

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
| `AWAITING_PAYMENT` | `PaymentSucceeded` | `ConfirmTicket` | `PAID` |
| `AWAITING_PAYMENT` | `PaymentFailed` | `ReleaseTicket` | `CANCELLED` |
| `AWAITING_PAYMENT` | `ReservationExpired` | - | `CANCELLED` |
| `PAID` | `TicketIssued` | `OrderCompleted` | `COMPLETED` |
| `PAID` | `ConfirmationFailed` | `RefundPayment` | `REFUND_PENDING` |
| `PAID` | `ReservationExpired` | - (`ConfirmTicket` cevabı beklenir) | `PAID` |
| `CANCELLED` | `PaymentSucceeded` | `RefundPayment` | `REFUND_PENDING` |
| `REFUND_PENDING` | `PaymentRefunded` | - | `REFUNDED` |

- **Geri alınamaz nokta:** ödeme alındıktan sonra önce ileri gidilir (tekrar denenir); bilet verilemiyorsa iade edilir.
- **Telafi adımları:** `ReleaseTicket` ve `RefundPayment`. İkisi de tekrar çağrılınca ek etki yaratmaz.
- **İade başarısız olursa:** Payment tekrar dener, sipariş `REFUND_PENDING` kalır.
- **Bilet durumu:** `AVAILABLE → RESERVED → SOLD`; bırakma veya süre dolmasıyla tekrar `AVAILABLE`.

**Ödünleşim:** Newman, saga birden fazla ekibe yayıldığında choreography'yi tercih eder. Biz akışı tek yerden okuyup iki haftada hata ayıklayabilmek için orchestration seçiyoruz. Risk, iş kurallarının Order'da toplanmasıdır; bu yüzden Order yalnızca sırayı yönetir.

## Mesaj sözleşmeleri (asenkron)

Servisler arasında senkron iş çağrısı yoktur (JWKS anahtarının alınması dışında); gereken veri mesajın içinde taşınır.

| Mesaj | Üreten → tüketen | Temel alanlar |
| --- | --- | --- |
| `EventPublished` | Event → Ticket | eventId, organizerId, title, startsAt |
| `ReserveTicket` | Order → Ticket | orderId, userId, ticketTypeId, quantity |
| `TicketReserved` | Ticket → Order | orderId, amount, currency, eventTitle, expiresAt |
| `ReservationFailed` | Ticket → Order | orderId, reason |
| `CreatePayment` | Order → Payment | orderId, userId, amount, currency |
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
| `POST /orders` | Order | `USER` | ticketTypeId, quantity | `202` orderId, status | `400`, `401` |
| `GET /orders/{id}` | Order | sipariş sahibi | - | `200` orderId, status, amount, currency, eventTitle, expiresAt | `403`, `404` |
| `GET /payments/{orderId}/session` | Payment | sipariş sahibi | - | `200` paymentUrl | `403`, `404` (henüz hazır değil) |
| `POST /payments/webhook` | Payment | sağlayıcı imzası | sağlayıcıya özgü | `200` | `400` |
| `GET /tickets/me` | Ticket | `USER` | - | `200` [ticketCode, eventTitle, ticketType] | `401` |

- **Hata gövdesi:** `{ "code": "...", "message": "...", "correlationId": "..." }`
- **Asenkron davranış:** `POST /orders` hemen döner; web `GET /orders/{id}` ucunu 2 saniyede bir sorgular.
- **Gecikme:** yeni etkinlik Ticket'a birkaç saniye sonra ulaşır; o sırada bilet türü uçları `404` dönebilir.

## Güvenlik

- Identity, RS256 imzalı access token üretir; 1 saat geçerli, refresh token yok.
- Token alanları: `sub` (userId), `email`, `role` (`USER` veya `ORGANIZER`).
- Rol kayıt sırasında seçilir.
- Gateway ve her servis token'ı JWKS ile doğrular; sahiplik kontrolünü servis yapar.
- Webhook JWT yerine sağlayıcı imzasıyla doğrulanır.
- Kart bilgisi yalnızca sağlayıcının sayfasında girilir. Anahtarlar repoya yazılmaz.

## Hata senaryoları ve dayanıklılık

| Durum | Davranış | Sipariş sonucu |
| --- | --- | --- |
| Stok yok | `ReservationFailed` | `CANCELLED` |
| Ödeme başarısız | `ReleaseTicket` | `CANCELLED` |
| 10 dakikada ödeme yok | Ticket stoğu geri alır, `ReservationExpired` | `CANCELLED` |
| Ödeme geldi, rezervasyon düşmüş | `ConfirmationFailed` veya iptal sonrası `PaymentSucceeded`, ardından `RefundPayment` | `REFUNDED` |
| Notification kapalı | Mesaj Kafka'da bekler, sonra gönderilir | `COMPLETED` |

- **Idempotency:** her tüketici işlediği `messageId` değerini saklar.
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
- Ödeme sağlayıcısını (Stripe test modu veya iyzico sandbox) Payment sorumlusu seçer (Kağan).
- Outbox kullanılıp kullanılmayacağına mesajlaşma sorumlusu karar verir (Ahmet Emre).
