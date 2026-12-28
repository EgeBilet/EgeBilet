# EgeBilet iş listesi

Sözleşmeler: [mimari-akis.md](mimari-akis.md)

## Issue'ya dönüştürme kuralları

Bu dosyayı Jira veya GitHub Issues'a aktaran kişi ya da agent için:

- `###` ile başlayan her başlık tek bir issue'dur. Başlık biçimi: `ID · başlık`.
- **Epic** alanı Jira'da epic, GitHub'da `epic:<ad>` etiketidir.
- **Puan** story point, **Öncelik** `P1` (mutlu yol) veya `P2` (hata yolu, kalite).
- **Bağımlılık** alanındaki ID'ler "blocked by" bağlantısıdır; önce tüm issue'ları açıp sonra bağlayın.
- Sorumlu adlarının GitHub/Jira hesapları aşağıdaki tabloda boştur. Boşsa issue'yu atamasız açın ve sorun.
- Açmadan önce aynı ID ile başlayan issue var mı kontrol edin.
- Kabul kriterleri görev listesi (`- [ ]`) olarak kalsın.

## Ekip ve yük dengesi

| Sorumlu | Alan | İş sayısı | Puan | Hesap adı |
| --- | --- | --- | --- | --- |
| Melisa Ronay Seven | api-gateway, organizatör ekranları, mimari | 7 | 29 | |
| Vesile Çelik | web-portal, Figma | 9 | 29 | |
| Buket Uğurlu | ticket-service | 8 | 30 | |
| Ahmet Emre Harsa | order-service, mesajlaşma | 8 | 32 | |
| Eray Keskiner | notification-service, Docker Compose, entegrasyon | 8 | 29 | |
| Muhsin Onur Kılınç | event-service, CI, izleme, uçtan uca test | 8 | 29 | |
| Berkay Uygur | identity-service | 7 | 29 | |
| Kağan Eşbah | payment-service | 8 | 29 | |

## Issue durumları

GitHub Projects panosunda `Status` alanı bu dört değeri alır.

| Durum | Ne zaman |
| --- | --- |
| Yapılacak | Başlanmadı; her issue böyle açılır |
| Sürüyor | Sorumlusu branch açtı; kişi başı en fazla 1 iş (beklemedeyse 2) |
| İncelemede | PR açıldı, onay bekliyor |
| Bitti | PR `main`'e birleşti ve kabul kriterleri sağlandı |

- **Engel:** ayrı bir durum değil, `engelli` etiketidir. Etiketi ekleyen yoruma neyi, kimden beklediğini yazar.
- **İsimlendirme:** branch `17-tck-04-rezervasyon` (başta issue numarası), PR başlığı `TCK-04 · Rezervasyon ve bırakma`, PR açıklamasında `Closes` ve issue numarası.
- **İnceleme eşleri:** Berkay ↔ Kağan, Ahmet Emre ↔ Buket, Eray ↔ Muhsin, Melisa ↔ Vesile. İnceleme isteğine aynı gün bakılır.

## Kişi bazında iş sırası

Herkes soldan sağa ilerler. Projects panosunda `Sıra` adlı sayı alanı bu sırayı tutar.

| Sorumlu | 1 | 2 | 3 | 4 | 5 | 6 |
| --- | --- | --- | --- | --- | --- | --- |
| Melisa | ARC-01 | GW-01 | GW-02 | ORG-01 | ORG-02 | |
| Vesile | WEB-01 | WEB-02 | WEB-03 | WEB-04 | WEB-05 | WEB-06 |
| Buket | TCK-01 | TCK-02 | TCK-03 | TCK-04 | TCK-06 | TCK-05 |
| Ahmet Emre | MSG-01 | ORD-01 | MSG-02 | ORD-02 | ORD-03 | ORD-04 |
| Eray | INF-01 | NTF-01 | NTF-02 | INT-01 | NTF-03 | |
| Muhsin | EVT-01 | CI-01 | EVT-02 | EVT-03 | OBS-01 | TST-01 |
| Berkay | IDN-01 | IDN-02 | IDN-03 | IDN-04 | IDN-05 | |
| Kağan | PAY-01 | PAY-02 | PAY-03 | PAY-04 | PAY-05 | PAY-06 |

**Başkalarını bekleten işler (önce bunlar):** INF-01, MSG-01 ve IDN-01 → IDN-04. Geciken olursa aynı gün gruba yazar.

## Ortak kurallar (her issue için geçerli)

- **Teknoloji:** Java 21, Spring Boot (tek sürüm, INF-01'de sabitlenir), servis başına ayrı PostgreSQL veritabanı, Next.js (React) + TypeScript.
- **Akış:** her issue ayrı branch ve PR; `main`'e en az bir onayla birleşir.
- **Bitti sayılması için:** kabul kriterleri sağlanır, birim testleri geçer, uçlar OpenAPI'de görünür, servis Compose ile ayağa kalkar.
- **Sözleşme değişikliği:** mesaj veya uç değişecekse önce `mimari-akis.md` güncellenir ve etkilenenlere haber verilir.
- **Bekleme yok:** bağımlılık bitmediyse sözleşmeye göre sahte (mock) yanıtla ilerlenir.

## Ortak temel ve gateway

### INF-01 · Docker Compose ortamı
Sorumlu: Eray Keskiner · Epic: Altyapı · Puan: 5 · Öncelik: P1 · Bağımlılık: yok

PostgreSQL, Kafka ve Mailpit'i yerelde ayağa kaldır.

- [ ] Tek komutla tüm bağımlılıklar açılır
- [ ] Servis başına ayrı veritabanı oluşur
- [ ] Portlar, ortam değişkenleri ve Spring Boot sürümü README'de yazar

### MSG-01 · Mesaj zarfı, şemalar ve topic'ler
Sorumlu: Ahmet Emre Harsa · Epic: Mesajlaşma · Puan: 3 · Öncelik: P1 · Bağımlılık: yok

- [ ] Her mesaj için örnek JSON `docs/` altında
- [ ] Topic adları ve anahtar kuralı yazılı
- [ ] Tekrar deneme ve dead-letter kuralı yazılı

### MSG-02 · Outbox ile güvenilir mesaj yayınlama
Sorumlu: Ahmet Emre Harsa · Epic: Mesajlaşma · Puan: 3 · Öncelik: P1 · Bağımlılık: INF-01, MSG-01, ORD-01

Veritabanı kaydı ile Kafka mesajı birbirinden kopmasın. Tasarım: `mimari-akis.md` → Mesaj güvenilirliği.

- [ ] `outbox` tablosu ve gönderici için örnek uygulama Order servisinde hazır
- [ ] Kafka kapalıyken oluşan mesaj, Kafka açılınca gönderilir
- [ ] İş işlemi geri alınırsa mesaj gönderilmez
- [ ] Tekrar gönderimde `messageId` değişmez
- [ ] Ticket, Payment ve Event sorumluları için kullanım notu yazılı
- [ ] Tüketicide `messageId` kaydı, durum değişikliği ve `outbox` satırı aynı işlemde yazılır

### ARC-01 · API sözleşme düzeni ve şema güncellemesi
Sorumlu: Melisa Ronay Seven · Epic: Mimari · Puan: 3 · Öncelik: P1 · Bağımlılık: yok

- [ ] OpenAPI dosyalarının yeri ve ortak hata gövdesi tanımlı
- [ ] Mimari şemada Event → Kafka ve gateway → Payment bağlantıları var

### GW-01 · Gateway yönlendirme ve CORS
Sorumlu: Melisa Ronay Seven · Epic: Gateway · Puan: 3 · Öncelik: P1 · Bağımlılık: INF-01

- [ ] `/api/v1` altındaki tüm uçlar doğru servise gider
- [ ] Web portal tarayıcıdan CORS hatası almadan çağırır

### GW-02 · Gateway JWT doğrulama
Sorumlu: Melisa Ronay Seven · Epic: Gateway · Puan: 5 · Öncelik: P1 · Bağımlılık: GW-01, IDN-03

- [ ] Geçersiz veya süresi dolmuş token `401` alır
- [ ] Açık uçlar ve webhook token'sız çalışır

## Identity

### IDN-01 · Servis iskeleti ve kullanıcı modeli
Sorumlu: Berkay Uygur · Epic: Identity · Puan: 3 · Öncelik: P1 · Bağımlılık: INF-01

- [ ] Servis açılır, kullanıcı tablosu oluşur
- [ ] Parola hash'lenerek saklanır

### IDN-02 · Kayıt ve giriş uçları
Sorumlu: Berkay Uygur · Epic: Identity · Puan: 5 · Öncelik: P1 · Bağımlılık: IDN-01

- [ ] `POST /auth/register` rol ile kayıt yapar, aynı e-posta `409` alır
- [ ] `POST /auth/login` yanlış parolada `401` döner

### IDN-03 · JWT üretimi ve JWKS
Sorumlu: Berkay Uygur · Epic: Identity · Puan: 5 · Öncelik: P1 · Bağımlılık: IDN-02

- [ ] RS256 token `sub`, `email`, `role` içerir, 1 saat geçerlidir
- [ ] Açık anahtar JWKS ucundan alınır

### IDN-04 · Servisler için ortak güvenlik ayarı
Sorumlu: Berkay Uygur · Epic: Identity · Puan: 5 · Öncelik: P1 · Bağımlılık: IDN-03

- [ ] Örnek bir resource server ayarı ve kullanım notu hazır
- [ ] Rol eksikse `403` döner
- [ ] Event, Ticket, Order ve Payment sorumluları ayarı uygulayabiliyor

### IDN-05 · Demo kullanıcıları ve güvenlik testleri
Sorumlu: Berkay Uygur · Epic: Identity · Puan: 3 · Öncelik: P2 · Bağımlılık: IDN-03

- [ ] Bir kullanıcı ve bir organizatör test hesabı seed edilir
- [ ] Hatalı ve süresi dolmuş token testleri geçer

## Event

### EVT-01 · Servis iskeleti ve etkinlik modeli
Sorumlu: Muhsin Onur Kılınç · Epic: Event · Puan: 3 · Öncelik: P1 · Bağımlılık: INF-01

- [ ] Servis açılır, etkinlik tablosu oluşur

### EVT-02 · Etkinlik uçları
Sorumlu: Muhsin Onur Kılınç · Epic: Event · Puan: 5 · Öncelik: P1 · Bağımlılık: EVT-01, IDN-04

- [ ] Liste ve detay token'sız çalışır
- [ ] `POST /events` yalnızca `ORGANIZER` için çalışır

### EVT-03 · EventPublished yayınlama
Sorumlu: Muhsin Onur Kılınç · Epic: Event · Puan: 3 · Öncelik: P1 · Bağımlılık: EVT-02, MSG-01, MSG-02

- [ ] Etkinlik oluşunca `organizerId` içeren mesaj `event.events` topic'ine yazılır

## Ticket

### TCK-01 · Servis iskeleti ve veri modeli
Sorumlu: Buket Uğurlu · Epic: Ticket · Puan: 3 · Öncelik: P1 · Bağımlılık: INF-01

- [ ] Etkinlik kopyası, bilet türü, rezervasyon ve bilet tabloları oluşur

### TCK-02 · EventPublished tüketimi
Sorumlu: Buket Uğurlu · Epic: Ticket · Puan: 2 · Öncelik: P1 · Bağımlılık: TCK-01, MSG-01

- [ ] Etkinlik kopyası kaydedilir, aynı mesaj iki kez gelirse tekrarlanmaz

### TCK-03 · Bilet türü uçları
Sorumlu: Buket Uğurlu · Epic: Ticket · Puan: 3 · Öncelik: P1 · Bağımlılık: TCK-02, IDN-04

- [ ] Yalnızca etkinliğin organizatörü bilet türü ekler
- [ ] Liste kalan stoğu gösterir

### TCK-04 · Rezervasyon ve bırakma
Sorumlu: Buket Uğurlu · Epic: Ticket · Puan: 8 · Öncelik: P1 · Bağımlılık: TCK-01, MSG-01, MSG-02

`ReserveTicket` ve `ReleaseTicket` komutlarını işle.

- [ ] Son bilet için eşzamanlı iki istekten yalnızca biri başarılı olur
- [ ] `TicketReserved` tutar ve `expiresAt` içerir, stok yoksa `ReservationFailed` gider
- [ ] `ReleaseTicket` tekrar gelirse stok iki kez artmaz
- [ ] Aynı `orderId` ile tekrar gelen `ReserveTicket` yeni rezervasyon açmaz, aynı sonucu yeniden yayınlar

### TCK-05 · Rezervasyon süresinin dolması
Sorumlu: Buket Uğurlu · Epic: Ticket · Puan: 3 · Öncelik: P1 · Bağımlılık: TCK-04

- [ ] 10 dakika sonra stok geri döner ve `ReservationExpired` gider
- [ ] Süre dolması, onay ve bırakma yarışırsa yalnızca biri kazanır (`WHERE status = 'RESERVED'`)

### TCK-06 · Onay, bilet kodu ve Biletlerim
Sorumlu: Buket Uğurlu · Epic: Ticket · Puan: 3 · Öncelik: P1 · Bağımlılık: TCK-04

- [ ] `ConfirmTicket` bilet kodu üretir ve `TicketIssued` gönderir
- [ ] Rezervasyon düşmüşse `ConfirmationFailed` gider
- [ ] `GET /tickets/me` yalnızca kullanıcının biletlerini döner
- [ ] Tekrar gelen `ConfirmTicket` yeni kod üretmez, aynı `TicketIssued` gönderilir

## Order

### ORD-01 · Servis iskeleti ve sipariş modeli
Sorumlu: Ahmet Emre Harsa · Epic: Order · Puan: 2 · Öncelik: P1 · Bağımlılık: INF-01

- [ ] Sipariş tablosu ve durum alanı oluşur

### ORD-02 · Sipariş uçları
Sorumlu: Ahmet Emre Harsa · Epic: Order · Puan: 3 · Öncelik: P1 · Bağımlılık: ORD-01, IDN-04

- [ ] `POST /orders` `202` döner
- [ ] `GET /orders/{id}` yalnızca sahibine açıktır
- [ ] `quantity` 1–10 dışındaysa `400` döner

### ORD-03 · Saga mutlu yol
Sorumlu: Ahmet Emre Harsa · Epic: Order · Puan: 5 · Öncelik: P1 · Bağımlılık: ORD-02, MSG-01, MSG-02

- [ ] Sipariş `PENDING`'den `COMPLETED`'a durum tablosuna göre ilerler
- [ ] `OrderCompleted` e-posta ve bilet kodlarını içerir

### ORD-04 · Telafi, geç mesaj ve idempotency
Sorumlu: Ahmet Emre Harsa · Epic: Order · Puan: 8 · Öncelik: P1 · Bağımlılık: ORD-03

- [ ] Durum tablosundaki iptal ve iade geçişlerinin tümü testli
- [ ] İptal sonrası `PaymentSucceeded` iadeyi başlatır
- [ ] Tekrarlanan veya beklenmeyen mesaj durumu bozmaz
- [ ] Süre dolunca `CancelPayment` gönderilir
- [ ] Takılan `PENDING`, `AWAITING_PAYMENT`, `PAID` ve `REFUND_PENDING` siparişler zamanlanmış görevle kurtarılır
- [ ] Aynı siparişe eşzamanlı iki mesaj durumu bozmaz (`@Version`)

## Payment

### PAY-01 · Servis iskeleti ve ödeme modeli
Sorumlu: Kağan Eşbah · Epic: Payment · Puan: 2 · Öncelik: P1 · Bağımlılık: INF-01

- [ ] Ödeme tablosu `orderId` ve `userId` ile oluşur

### PAY-02 · Sağlayıcı seçimi ve sahte sağlayıcı
Sorumlu: Kağan Eşbah · Epic: Payment · Puan: 3 · Öncelik: P1 · Bağımlılık: PAY-01

Stripe test modu veya iyzico sandbox arasında karar ver.

- [ ] Karar ve gerekçesi `mimari-akis.md` içinde yazılı
- [ ] Sahte sağlayıcı ile başarılı ve başarısız ödeme denenebilir

### PAY-03 · Ödeme oturumu
Sorumlu: Kağan Eşbah · Epic: Payment · Puan: 5 · Öncelik: P1 · Bağımlılık: PAY-02, MSG-01, MSG-02, IDN-04

- [ ] `CreatePayment` sağlayıcıda test oturumu açar
- [ ] Session ucu ödeme adresini yalnızca sipariş sahibine verir
- [ ] `CancelPayment` sağlayıcıdaki oturumu kapatır, session ucu `404` döner
- [ ] `expiresAt` geçmiş `CreatePayment` için oturum açılmaz

### PAY-04 · Webhook ve ödeme sonucu
Sorumlu: Kağan Eşbah · Epic: Payment · Puan: 5 · Öncelik: P1 · Bağımlılık: PAY-03, GW-01

- [ ] Sağlayıcı imzası doğrulanır
- [ ] `PaymentSucceeded` veya `PaymentFailed` yayınlanır, aynı bildirim iki kez işlenmez
- [ ] Yerelde webhook alma adımları yazılı (Stripe CLI veya tünel)

### PAY-05 · İade
Sorumlu: Kağan Eşbah · Epic: Payment · Puan: 3 · Öncelik: P2 · Bağımlılık: PAY-04

- [ ] `RefundPayment` iade yapar ve `PaymentRefunded` gönderir
- [ ] Aynı ödeme iki kez iade edilmez
- [ ] Tekrar gelen `RefundPayment` için `PaymentRefunded` yeniden gönderilir

### PAY-06 · Zaman aşımı, tekrar ve idempotency
Sorumlu: Kağan Eşbah · Epic: Payment · Puan: 3 · Öncelik: P2 · Bağımlılık: PAY-03

- [ ] Sağlayıcı çağrılarında zaman aşımı ve sınırlı tekrar var
- [ ] Tekrarlanan `CreatePayment` ikinci ödeme açmaz

## Notification

### NTF-01 · Servis iskeleti ve OrderCompleted tüketimi
Sorumlu: Eray Keskiner · Epic: Notification · Puan: 3 · Öncelik: P1 · Bağımlılık: INF-01, MSG-01

- [ ] Mesaj alınır ve gönderim kaydı oluşur

### NTF-02 · QR biletli e-posta
Sorumlu: Eray Keskiner · Epic: Notification · Puan: 5 · Öncelik: P1 · Bağımlılık: NTF-01

- [ ] Bilet kodu QR görseli olarak Mailpit'teki e-postada görünür

### NTF-03 · Tekrar deneme ve idempotency
Sorumlu: Eray Keskiner · Epic: Notification · Puan: 3 · Öncelik: P2 · Bağımlılık: NTF-02

- [ ] Gönderim hatasında tekrar denenir, aynı sipariş için iki e-posta gitmez

### INT-01 · Servisleri Compose'a ekleme ve ilk entegrasyon
Sorumlu: Eray Keskiner · Epic: Entegrasyon · Puan: 5 · Öncelik: P1 · Bağımlılık: INF-01, GW-02, EVT-03, TCK-06, ORD-03, PAY-03, NTF-02

Her servis sorumlusu kendi Dockerfile'ını yazar; bu iş birleştirmeyi kapsar.

- [ ] Tüm sistem tek komutla açılır
- [ ] Mutlu yol bir kez uçtan uca çalıştırılmış ve sorunlar issue olarak açılmış

## Web

### WEB-01 · Figma tasarımları
Sorumlu: Vesile Çelik · Epic: Web · Puan: 5 · Öncelik: P1 · Bağımlılık: yok

- [ ] Mimari dokümandaki tüm ekranlar ve halleri çizili (organizatör ekranları dahil)

### WEB-02 · React iskeleti ve API istemcisi
Sorumlu: Vesile Çelik · Epic: Web · Puan: 3 · Öncelik: P1 · Bağımlılık: yok

- [ ] Yönlendirme, token saklama ve ortak hata gösterimi hazır

### WEB-03 · Kayıt ve giriş ekranları
Sorumlu: Vesile Çelik · Epic: Web · Puan: 3 · Öncelik: P1 · Bağımlılık: WEB-01, WEB-02, IDN-02

- [ ] Kullanıcı kayıt olup giriş yapar, hatalar ekranda görünür

### WEB-04 · Etkinlik listesi ve detayı
Sorumlu: Vesile Çelik · Epic: Web · Puan: 3 · Öncelik: P1 · Bağımlılık: WEB-01, WEB-02, EVT-02, TCK-03

- [ ] Liste, detay, bilet türleri ve tükendi hali çalışır

### WEB-05 · Satın alma, ödeme ve sonuç ekranları
Sorumlu: Vesile Çelik · Epic: Web · Puan: 5 · Öncelik: P1 · Bağımlılık: WEB-04, ORD-02, PAY-03

- [ ] Sipariş durumu sorgulanır, ödeme sayfasına yönlendirilir
- [ ] Süre doldu, başarısız ve iade halleri gösterilir

### WEB-06 · Biletlerim ekranı
Sorumlu: Vesile Çelik · Epic: Web · Puan: 2 · Öncelik: P1 · Bağımlılık: WEB-02, TCK-06

- [ ] Biletler QR koduyla listelenir

### ORG-01 · Organizatör: etkinlik ekleme ekranı
Sorumlu: Melisa Ronay Seven · Epic: Web · Puan: 5 · Öncelik: P1 · Bağımlılık: WEB-01, WEB-02, EVT-02

- [ ] Yalnızca organizatör görür ve etkinlik oluşturur

### ORG-02 · Organizatör: bilet türü ekleme ekranı
Sorumlu: Melisa Ronay Seven · Epic: Web · Puan: 5 · Öncelik: P1 · Bağımlılık: ORG-01, TCK-03

- [ ] Ad, fiyat ve adet girilerek bilet türü eklenir
- [ ] Etkinlik henüz hazır değilse kullanıcıya bilgi verilir

## Kalite

### CI-01 · GitHub Actions derleme ve test
Sorumlu: Muhsin Onur Kılınç · Epic: Altyapı · Puan: 3 · Öncelik: P1 · Bağımlılık: yok

- [ ] Her PR'da değişen servisler derlenir ve testleri koşar

### OBS-01 · correlationId ile loglama
Sorumlu: Muhsin Onur Kılınç · Epic: Altyapı · Puan: 2 · Öncelik: P2 · Bağımlılık: MSG-01

- [ ] Ortak log biçimi ve örnek uygulama hazır; her sorumlu kendi servisine ekler
- [ ] Bir siparişin tüm adımları `orderId` ile bulunur

### TST-01 · Uçtan uca test senaryoları
Sorumlu: Muhsin Onur Kılınç · Epic: Entegrasyon · Puan: 5 · Öncelik: P2 · Bağımlılık: INT-01, ORD-04, PAY-05, TCK-05

- [ ] Mutlu yol, tükendi, ödeme başarısız ve süre doldu senaryoları tekrar çalıştırılabilir
- [ ] Demo adımları yazılı

## İkinci tur: eksik temel özellikler

Demo sonrasında yapılır. Birinci turdaki satın alma, ödeme ve bilet işleri bitmeden ikinci tura başlanmaz; istisna ARC-02.

### Önem sırası

| Sıra | Özellik | İşler |
| --- | --- | --- |
| 1 | Bilet iptali ve ücret iadesi | ORD-06, TCK-07, PAY-07, NTF-05, WEB-07, TST-02 |
| 2 | Siparişlerim listesi | ORD-05, WEB-07 |
| 3 | Şifre sıfırlama | IDN-06, NTF-04, NTF-06, WEB-08 |
| 4 | Organizatör: etkinliklerim, düzenleme, satış özeti | EVT-04, TCK-08, ORG-03 |
| 5 | Profil ve parola değiştirme | IDN-07, WEB-09 |
| 6 | Etkinlik kategorisi | EVT-05, WEB-09, ORG-03 |

### Dağılım

Yeni işlerde herkese 8 puan düşer. Kullanıcı ekranları Vesile'de, organizatör ekranları Melisa'da kalır.

| Sorumlu | 1 | 2 | 3 | Puan |
| --- | --- | --- | --- | --- |
| Melisa | ARC-02 (3) | ORG-03 (5) | | 8 |
| Vesile | WEB-07 (3) | WEB-08 (3) | WEB-09 (2) | 8 |
| Buket | TCK-07 (5) | TCK-08 (3) | | 8 |
| Ahmet Emre | ORD-05 (3) | ORD-06 (5) | | 8 |
| Eray | NTF-05 (3) | NTF-04 (3) | NTF-06 (2) | 8 |
| Muhsin | EVT-04 (5) | EVT-05 (3) | | 8 |
| Berkay | IDN-06 (5) | IDN-07 (3) | | 8 |
| Kağan | PAY-07 (5) | TST-02 (3) | | 8 |

### İptal ve iade kuralları (öneri, ARC-02 ile kesinleşir)

- Yalnızca `COMPLETED` sipariş, sahibi tarafından iptal edilir.
- Siparişin tamamı iptal edilir; tek bilet veya kısmi iade yoktur.
- Etkinliğe 24 saatten az kaldıysa iptal reddedilir. Süreyi etkinlik tarihini bilen Ticket kontrol eder.
- İade tutarı ödenen tutarın tamamıdır; kesinti yoktur.
- Akış: Order iptali ister → Ticket biletleri geçersiz kılıp stoğu geri verir veya reddeder → Order `RefundPayment` gönderir → Payment iade eder → Notification e-posta yollar.

### Bu turda da kapsam dışı

Organizatörün etkinliği iptal etmesi (toplu iade), etkinlik tarihini değiştirme, kısmi iade, e-posta doğrulama, sosyal hesapla giriş, SMS, etkinlik görseli, kartta fiyat, sayfalama, giriş denemesi sınırı.

### ARC-02 · İkinci tur sözleşmeleri
Sorumlu: Melisa Ronay Seven · Epic: Mimari · Puan: 3 · Öncelik: P2 · Bağımlılık: yok

- [ ] Yeni uçlar, mesajlar, sipariş durumları ve hata kodları `mimari-akis.md` ve ekip rehberinde yazılı
- [ ] "Kapsam dışı" maddesi ikinci turla uyumlu
- [ ] `/events/{id}/sales` gateway'de ticket-service'e gider, `/events/mine` token ister

**Sınır (yapmaz):** servis kodu yazmaz; kuralları etkilenen sorumlularla birlikte netleştirir.

### ORD-05 · Siparişlerim ucu
Sorumlu: Ahmet Emre Harsa · Epic: Order · Puan: 3 · Öncelik: P2 · Bağımlılık: ARC-02, ORD-02

- [ ] `GET /orders` yalnızca token sahibinin siparişlerini yeniden eskiye döner
- [ ] Her satırda `orderId`, `status`, `reason`, `amount`, `currency`, `eventTitle` var

**Sınır (yapmaz):** sayfalama ve filtre yok.

### ORD-06 · Sipariş iptali ve iade akışı
Sorumlu: Ahmet Emre Harsa · Epic: Order · Puan: 5 · Öncelik: P2 · Bağımlılık: ARC-02, ORD-04, TCK-07, PAY-05

- [ ] `POST /orders/{id}/cancel` yalnızca sahibine ve `COMPLETED` siparişe açık
- [ ] Ticket onaylarsa `RefundPayment` gönderilir, sipariş `REFUND_PENDING` → `REFUNDED` olur
- [ ] Ticket reddederse sipariş `COMPLETED` kalır ve neden döner
- [ ] Tekrarlanan istek ikinci iade başlatmaz

**Sınır (yapmaz):** süre kuralını kendisi hesaplamaz, sağlayıcıyı çağırmaz.

### TCK-07 · Bilet iptali ve stok iadesi
Sorumlu: Buket Uğurlu · Epic: Ticket · Puan: 5 · Öncelik: P2 · Bağımlılık: ARC-02, TCK-06

- [ ] İptal komutu biletleri geçersiz kılar ve stoğu geri verir
- [ ] Süre kuralına uymayan istek reddedilir
- [ ] Tekrar gelen komut stoğu iki kez artırmaz
- [ ] İptal edilen bilet `GET /tickets/me` içinde geçerli görünmez

**Sınır (yapmaz):** ücret iadesi ve e-posta işlerine karışmaz.

### TCK-08 · Organizatör satış özeti
Sorumlu: Buket Uğurlu · Epic: Ticket · Puan: 3 · Öncelik: P2 · Bağımlılık: ARC-02, TCK-06

- [ ] `GET /events/{id}/sales` bilet türü başına satılan ve kalan adedi döner
- [ ] Yalnızca etkinliğin organizatörü görür

**Sınır (yapmaz):** alıcı bilgisi ve gelir raporu vermez.

### PAY-07 · İade durumu ve başarısız iade takibi
Sorumlu: Kağan Eşbah · Epic: Payment · Puan: 5 · Öncelik: P2 · Bağımlılık: ARC-02, PAY-05

- [ ] Ödeme kaydında iade durumu ve zamanı tutulur
- [ ] Sağlayıcı hata verirse iade sınırlı sayıda yeniden denenir, sonra loglanır
- [ ] Sipariş sahibi ödeme ve iade durumunu sorgulayabilir
- [ ] Sahte sağlayıcıyla başarısız iade denenebilir

**Sınır (yapmaz):** iptale izin verilip verilmeyeceğine karar vermez.

### TST-02 · İptal ve iade uçtan uca testleri
Sorumlu: Kağan Eşbah · Epic: Entegrasyon · Puan: 3 · Öncelik: P2 · Bağımlılık: ORD-06, PAY-07, NTF-05

- [ ] Başarılı iptal, süre geçmiş iptal, tekrarlanan istek ve başarısız iade senaryoları tekrar çalıştırılabilir
- [ ] Deneme adımları yazılı

**Sınır (yapmaz):** bulduğu hataları başka serviste kendisi düzeltmez, issue açar.

### NTF-04 · Şifre sıfırlama e-postası
Sorumlu: Eray Keskiner · Epic: Notification · Puan: 3 · Öncelik: P2 · Bağımlılık: ARC-02, NTF-01, IDN-06

- [ ] Sıfırlama mesajı gelince bağlantı içeren e-posta Mailpit'te görünür
- [ ] Aynı mesaj iki e-posta göndermez

**Sınır (yapmaz):** token üretmez ve doğrulamaz; token loga yazılmaz.

### NTF-05 · İptal ve iade e-postası
Sorumlu: Eray Keskiner · Epic: Notification · Puan: 3 · Öncelik: P2 · Bağımlılık: ARC-02, NTF-02, ORD-06

- [ ] İade tamamlanınca sipariş sahibine e-posta gider
- [ ] Aynı sipariş için iki e-posta gitmez

**Sınır (yapmaz):** iade tutarını hesaplamaz, mesajdakini yazar.

### NTF-06 · Gerçek SMTP ayarı
Sorumlu: Eray Keskiner · Epic: Notification · Puan: 2 · Öncelik: P2 · Bağımlılık: NTF-02

- [ ] SMTP adresi ve kimlik bilgisi ortam değişkeninden alınır, depoda yer almaz
- [ ] Yerelde varsayılan Mailpit kalır, ücretsiz bir sağlayıcıyla bir deneme yapılır

**Sınır (yapmaz):** alan adı satın alma ve toplu e-posta yok.

### EVT-04 · Organizatörün etkinlikleri ve düzenleme
Sorumlu: Muhsin Onur Kılınç · Epic: Event · Puan: 5 · Öncelik: P2 · Bağımlılık: ARC-02, EVT-02

- [ ] `GET /events/mine` yalnızca organizatörün kendi etkinliklerini döner
- [ ] `PUT /events/{id}` ile sahibi ad, mekân ve açıklamayı değiştirir, başkası `403` alır

**Sınır (yapmaz):** tarih değiştirme, etkinlik silme veya iptal yok.

### EVT-05 · Etkinlik kategorisi
Sorumlu: Muhsin Onur Kılınç · Epic: Event · Puan: 3 · Öncelik: P2 · Bağımlılık: ARC-02, EVT-02

- [ ] Sabit bir kategori listesi var (konser, tiyatro, buluşma, diğer)
- [ ] Oluşturma, liste ve detayda `category` alanı var
- [ ] Eski etkinlikler yeni bir migration ile `diğer` olur

**Sınır (yapmaz):** serbest etiket ve kategori yönetim ekranı yok.

### IDN-06 · Şifre sıfırlama uçları
Sorumlu: Berkay Uygur · Epic: Identity · Puan: 5 · Öncelik: P2 · Bağımlılık: ARC-02, IDN-02, MSG-02

- [ ] Sıfırlama isteği, e-posta kayıtlı olsa da olmasa da aynı yanıtı döner
- [ ] Token tek kullanımlık, en çok 30 dakika geçerli ve hash'li saklanır
- [ ] Geçerli token ile yeni parola belirlenir, eskisiyle giriş yapılamaz

**Sınır (yapmaz):** e-postayı kendisi göndermez, mesaj yayınlar.

### IDN-07 · Profil ve parola değiştirme uçları
Sorumlu: Berkay Uygur · Epic: Identity · Puan: 3 · Öncelik: P2 · Bağımlılık: ARC-02, IDN-04

- [ ] Token sahibi e-posta, rol ve kayıt tarihini görür
- [ ] Eski parola doğruysa yeni parola kaydedilir

**Sınır (yapmaz):** e-posta veya rol değiştirme, hesap silme yok.

### WEB-07 · Siparişlerim ve iptal ekranı
Sorumlu: Vesile Çelik · Epic: Web · Puan: 3 · Öncelik: P2 · Bağımlılık: ORD-05, ORD-06, WEB-05

- [ ] Kullanıcı siparişlerini ve durumlarını görür
- [ ] İptal öncesi onay istenir; reddedilirse neden gösterilir
- [ ] İade sürüyor ve iade edildi halleri görünür

**Sınır (yapmaz):** iptal kuralını tarayıcıda hesaplamaz.

### WEB-08 · Şifremi unuttum ve yeni parola ekranları
Sorumlu: Vesile Çelik · Epic: Web · Puan: 3 · Öncelik: P2 · Bağımlılık: IDN-06, NTF-04

- [ ] Giriş ekranından şifre sıfırlama istenir
- [ ] E-postadaki bağlantıyla yeni parola belirlenir
- [ ] Süresi dolmuş bağlantı anlaşılır bir mesaj gösterir

**Sınır (yapmaz):** e-posta doğrulama ekranı yok.

### WEB-09 · Profil ekranı ve kategori filtresi
Sorumlu: Vesile Çelik · Epic: Web · Puan: 2 · Öncelik: P2 · Bağımlılık: IDN-07, EVT-05

- [ ] Profilde bilgiler görünür ve parola değiştirilir
- [ ] Liste kategoriye göre filtrelenir

**Sınır (yapmaz):** organizatör formlarına dokunmaz (ORG-03).

### ORG-03 · Organizatör: etkinliklerim ekranı
Sorumlu: Melisa Ronay Seven · Epic: Web · Puan: 5 · Öncelik: P2 · Bağımlılık: EVT-04, EVT-05, TCK-08

- [ ] Organizatör kendi etkinliklerini listeler ve düzenler
- [ ] Etkinlik eklerken ve düzenlerken kategori seçilir
- [ ] Bilet türü başına satılan ve kalan adet görünür

**Sınır (yapmaz):** etkinlik iptali ve gelir raporu yok.
