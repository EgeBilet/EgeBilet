# EgeBilet mimari akış dokümanı

Tarih: 24 Aralık 2026

## Amaç ve kapsam

Hedef, tek bir satın alma akışı için servis sınırlarını, mesajları ve ekranları kodlamadan önce netleştirmek.

- **Kapsamda:** giriş, etkinlik listesi, bilet seçme, test ödemesi, QR biletli e-posta (Mailpit).
- **Hata yolları:** bilet tükendi, ödeme başarısız, rezervasyon süresi doldu.
- **Zaman kalırsa:** organizatör ekranları, etkinlik iptali, AI ile etkinlik açıklaması üretme.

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

Her veri tek bir servise aittir; diğerleri onu API veya mesajla alır. Sorumlular öneridir.

| Servis | Sorumlu | Sahip olduğu veri | Yapmaz |
| --- | --- | --- | --- |
| Identity | Berkay | Kullanıcı, rol, anahtarlar (JWKS) | Sipariş veya bilet bilgisi tutmaz |
| Event | Muhsin | Etkinlik adı, tarih, mekân, açıklama | Stok ve fiyat tutmaz |
| Ticket | Buket | Bilet türü, fiyat, stok, rezervasyon, QR kodu | Ödeme ve e-posta bilmez |
| Order | Ahmet Emre | Sipariş, saga durumu | Stok veya ödeme kuralı uygulamaz |
| Payment | Kağan | Ödeme kaydı, sağlayıcı referansı | Kart bilgisi saklamaz |
| Notification | Eray | Gönderim kaydı, e-posta şablonu | QR kodu üretmez |
| API Gateway | Berkay | Veri yok | İş kuralı içermez |
| Web Portal | Vesile | Veri yok | Servisleri yalnızca gateway üzerinden çağırır |

Ticket, etkinliği `EventPublished` olayıyla öğrenir ve gereken alanların kopyasını tutar. Bunun için Event Service de Kafka'ya bağlanmalıdır.

## Satın alma akışı

Akış, Order servisinin yönettiği (orchestrated) bir saga'dır.

```mermaid
sequenceDiagram
    participant W as Web
    participant O as Order
    participant T as Ticket
    participant P as Payment
    participant N as Notification
    W->>O: 1. Sipariş ver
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

Web ile servisler arasında API Gateway vardır; servisler arası mesajlar Kafka üzerinden gider. Web, sipariş durumunu `GET /orders/{id}` ile sorgular.

- **Sipariş:** `PENDING → AWAITING_PAYMENT → PAID → COMPLETED`; hata halinde `CANCELLED` veya `REFUNDED`.
- **Bilet:** `AVAILABLE → RESERVED → SOLD`; hata halinde tekrar `AVAILABLE`.

**Ödünleşim:** Newman, saga birden fazla ekibe yayıldığında choreography'yi tercih eder. Biz akışı tek yerden okuyup iki haftada hata ayıklayabilmek için orchestration seçiyoruz. Risk, iş kurallarının Order'da toplanmasıdır; bu yüzden Order yalnızca sırayı yönetir.

## Mesaj ve API sözleşmeleri

Servisler arasında senkron çağrı yoktur; gereken veri mesajın içinde taşınır.

| Mesaj | Üreten → tüketen | Temel alanlar |
| --- | --- | --- |
| `EventPublished` | Event → Ticket | eventId, title, startsAt |
| `ReserveTicket` | Order → Ticket | orderId, ticketTypeId, quantity |
| `TicketReserved` / `ReservationFailed` | Ticket → Order | orderId, amount, currency, eventTitle, expiresAt / reason |
| `CreatePayment` | Order → Payment | orderId, amount, currency |
| `PaymentSucceeded` / `PaymentFailed` | Payment → Order | orderId, paymentId / reason |
| `ConfirmTicket` / `ReleaseTicket` | Order → Ticket | orderId |
| `TicketIssued` / `ConfirmationFailed` | Ticket → Order | orderId, qrCodes / reason |
| `ReservationExpired` | Ticket → Order | orderId |
| `RefundPayment` | Order → Payment | orderId, paymentId |
| `OrderCompleted` | Order → Notification | orderId, email, eventTitle, qrCodes |

Her mesaj aynı zarfı kullanır: `messageId`, `correlationId` (= orderId), `type`, `version`, `occurredAt`, `payload`. Kafka anahtarı orderId'dir (`EventPublished` için eventId). Tüketiciler tanımadığı alanları yok sayar.

| REST ucu (gateway üzerinden) | Servis |
| --- | --- |
| `POST /auth/register`, `POST /auth/login` | Identity |
| `GET /events`, `GET /events/{id}`, `POST /events` | Event |
| `GET /events/{id}/ticket-types`, `POST /events/{id}/ticket-types`, `GET /tickets/me` | Ticket |
| `POST /orders`, `GET /orders/{id}` | Order |
| `GET /payments/{orderId}/session`, `POST /payments/webhook` | Payment |

## Hata senaryoları ve dayanıklılık

Ödemeden önceki hatalar rezervasyonu bırakır; ödemeden sonraki hatalar önce tekrar denenir.

| Durum | Davranış | Sipariş sonucu |
| --- | --- | --- |
| Stok yok | `ReservationFailed` | `CANCELLED` |
| Ödeme başarısız | `ReleaseTicket` | `CANCELLED` |
| 10 dakikada ödeme yok | Ticket stoğu geri alır, `ReservationExpired` | `CANCELLED` |
| Ödeme geldi, rezervasyon düşmüş | `ConfirmationFailed`, ardından `RefundPayment` | `REFUNDED` |
| Notification kapalı | Mesaj Kafka'da bekler, sonra gönderilir | `COMPLETED` |

- **Idempotency:** her tüketici işlediği `messageId` değerini saklar; aynı mesaj iki kez bilet veya ödeme üretmez.
- **Zaman aşımı ve tekrar:** dış ödeme çağrısında zaman aşımı ve sınırlı tekrar deneme.
- **İzleme:** loglarda `correlationId`.
- **Güvenlik:** servisler JWT'yi JWKS ile doğrular; roller `USER` ve `ORGANIZER`. Webhook JWT yerine sağlayıcı imzasıyla doğrulanır.

**Test ödemesi:** önce sahte bir sağlayıcı, sonra Stripe test modu veya iyzico sandbox. Kart bilgisi sağlayıcının sayfasında girilir, bizim servislere gelmez. Test anahtarları repoya yazılmaz.

## Figma ekranları

Altı ekran satın alma akışını baştan sona kapsar.

| Ekran | Çağırdığı uçlar | Çizilecek haller |
| --- | --- | --- |
| Giriş / kayıt | `/auth/login`, `/auth/register` | hatalı parola |
| Etkinlik listesi | `GET /events` | yükleniyor, boş |
| Etkinlik detayı ve bilet seçimi | `GET /events/{id}`, `GET /events/{id}/ticket-types`, `POST /orders` | tükendi |
| Ödeme | `GET /orders/{id}`, `GET /payments/{orderId}/session` | kalan süre, süre doldu |
| Sipariş sonucu | `GET /orders/{id}` | işleniyor, başarılı, başarısız, iade |
| Biletlerim (QR) | `GET /tickets/me` | boş |

## Açık kararlar

- [ ] Rezervasyon süresi 10 dakika yeterli mi? --> Eve4t
- [ ] Bir siparişte birden fazla bilet türü olacak mı? Öneri: hayır.
- [ ] Veritabanı ile Kafka tutarlılığı için outbox kullanılacak mı?
- [ ] Şemaya eklenecekler: Event → Kafka bağlantısı ve gateway → Payment rotası.
