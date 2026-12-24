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

Java 21, Spring Boot, PostgreSQL (servis başına ayrı veritabanı), Kafka, React + TypeScript, Docker Compose.

Her servis kendi verisinin sahibidir. Servisler Kafka mesajlarıyla haberleşir; satın alma akışını Order servisi yönetir.

## Dokümanlar

- [Mimari akış](docs/mimari-akis.md): servis sınırları, saga, mesaj ve REST sözleşmeleri
- [İş listesi](docs/is-listesi.md): ekip, sorumluluklar, issue'lar ve çalışma kuralları
- [Figma tasarımı](https://www.figma.com/design/IxYpWthjQnI2Lw8PLTLXyD/EgeBilet?node-id=1-1105): ekranların web ve mobil halleri (`v2 · web ve mobil` sayfası)

## Katkı

Her iş ayrı branch ve PR ile ilerler; `main`'e en az bir onayla birleşir. Ayrıntılar [iş listesinde](docs/is-listesi.md).

## Lisans

[MIT](LICENSE)
