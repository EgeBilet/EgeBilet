# EgeBilet

Mikroservis mimarisiyle geliştirilen bir etkinlik bilet satış uygulaması. Hedef, tek bir satın alma akışını uçtan uca çalıştırmak.

> **Durum:** Tasarım aşamasında. Mimari ve iş listesi hazır, servis klasörleri henüz boş.

## Kapsam

- Kayıt ve giriş
- Organizatörün etkinlik ve bilet türü eklemesi
- Etkinlik listesi ve bilet seçimi
- Test ödemesi
- QR biletli e-posta (yerelde Mailpit)
- Hata yolları: bilet tükendi, ödeme başarısız, rezervasyon süresi doldu

## Servisler

| Klasör | Görevi |
| --- | --- |
| `web-portal` | Web arayüzü |
| `api-gateway` | Yönlendirme ve kimlik doğrulama |
| `identity-service` | Kullanıcı, rol ve token |
| `event-service` | Etkinlik bilgileri |
| `ticket-service` | Bilet türü, stok ve rezervasyon |
| `order-service` | Sipariş ve satın alma akışı (saga) |
| `payment-service` | Ödeme ve iade |
| `notification-service` | Biletli e-posta |

## Teknoloji

Java 21, Spring Boot, PostgreSQL (servis başına ayrı veritabanı), Kafka, Next.js (React) + TypeScript, Docker Compose.

Her servis kendi verisinin sahibidir. Servisler Kafka mesajlarıyla haberleşir; satın alma akışını Order servisi yönetir.

## Yerel ortam

Altyapıyı (PostgreSQL, Kafka, Mailpit) tek komutla açar. Gereken: Docker Desktop (Compose v2).

```bash
cp .env.example .env   # isteğe bağlı; yazılmazsa varsayılanlar kullanılır
docker compose up -d
docker compose ps      # kafka-init "Exited (0)" olur; diğerleri healthy
docker compose down    # durdurur, veriler kalır
docker compose down -v # durdurur ve tüm veriyi siler (veritabanları baştan kurulur)
```

### Portlar

| Bileşen | Bilgisayarından | Compose içinden | `.env` değişkeni |
| --- | --- | --- | --- |
| PostgreSQL | `localhost:5432` | `postgres:5432` | `POSTGRES_PORT` |
| Kafka | `localhost:9092` | `kafka:19092` | `KAFKA_PORT` |
| Mailpit SMTP | `localhost:1025` | `mailpit:1025` | `MAILPIT_SMTP_PORT` |
| Mailpit arayüzü | http://localhost:8025 | - | `MAILPIT_UI_PORT` |

Bilgisayarında çalışan bir servis (IDE, `mvn spring-boot:run`) `localhost` adreslerini, Compose içine eklenen servis konteyneri `Compose içinden` sütunundaki adresleri kullanır. Bir port doluysa `.env` içinde değiştir.

### Veritabanları

Tek PostgreSQL sunucusunda servis başına ayrı veritabanı ve kullanıcı vardır. Bir servisin kullanıcısı başka servisin veritabanına bağlanamaz.

| Servis | Veritabanı | Kullanıcı | Parola |
| --- | --- | --- | --- |
| identity-service | `identity_db` | `identity` | `identity` |
| event-service | `event_db` | `event` | `event` |
| ticket-service | `ticket_db` | `ticket` | `ticket` |
| order-service | `order_db` | `order` | `order` |
| payment-service | `payment_db` | `payment` | `payment` |
| notification-service | `notification_db` | `notification` | `notification` |

Örnek Spring ayarı:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/notification_db
spring.datasource.username=notification
spring.datasource.password=notification
```

`egebilet` / `egebilet` yönetici kullanıcısıdır; veritabanlarını elle incelemek içindir, servisler kullanmaz. Tüm parolalar yalnızca yerel ortam içindir.

Ortamı bu kullanıcılar eklenmeden önce kurduysan bir kez `docker compose down -v` çalıştırıp yeniden aç (yerel veriler silinir).

### Kafka topic'leri

`kafka-init` konteyneri [mimari dokümandaki](docs/mimari-akis.md) topic'leri ve her biri için `<topic>.dlt` dead-letter topic'ini 3 bölümle (partition) oluşturur: `event.events`, `ticket.commands`, `ticket.events`, `payment.commands`, `payment.events`, `order.events`. Otomatik topic oluşturma kapalıdır; yanlış yazılmış bir topic adı sessizce yeni topic açmaz, hata verir. Liste değişirse `infra/kafka/create-topics.sh` güncellenir.

### E-posta

Mailpit gönderilen e-postaları dışarı yollamaz, yakalar. Spring ayarı: `spring.mail.host=localhost`, `spring.mail.port=1025`, kimlik doğrulama ve TLS yok. Gelen kutusu: http://localhost:8025

### Sürümler

| Bileşen | Sürüm |
| --- | --- |
| Java | 21 |
| Spring Boot | 4.2.1 (tüm servislerde aynı sürüm) |
| PostgreSQL | 17 |
| Kafka | 4.3.2 (KRaft, ZooKeeper yok) |
| Mailpit | 1.32 |

Servis Dockerfile'ları bu ortamda yoktur; her servis sahibi kendininkini yazar, birleştirmeyi INT-01 yapar.

## Dokümanlar

- [Ekip rehberi](docs/ekip-rehberi.md): **önce bunu oku**; ortak kararlar, branch ve PR düzeni, iki günlük plan
- [Yerel ortam rehberi](docs/yerel-ortam.md): kurulum adımları, servis bağlantı ayarları, sorun giderme
- [Mimari akış](docs/mimari-akis.md): servis sınırları, saga, mesaj ve REST sözleşmeleri
- [Güvenlik ayarı](docs/guvenlik-ayari.md): servisler için kopyalanabilir token doğrulama
- [İş listesi](docs/is-listesi.md): ekip, sorumluluklar, issue'lar ve çalışma kuralları
- [Figma tasarımı](https://www.figma.com/design/IxYpWthjQnI2Lw8PLTLXyD/EgeBilet?node-id=1-1105): ekranların web ve mobil halleri (`v2 · web ve mobil` sayfası)

## Katkı

Her iş ayrı branch ve PR ile ilerler; `main`'e en az bir onayla birleşir. Ayrıntılar [iş listesinde](docs/is-listesi.md).

## Lisans

[MIT](LICENSE)
