# Ekip rehberi

Herkesin ve kullandığı yapay zekâ asistanının **işe başlamadan önce okuyacağı** dosya. Kararları, çalışma düzenini ve teslim planını tek yerde toplar.

- Servis sınırları, mesajlar ve uçlar: [mimari-akis.md](mimari-akis.md)
- Issue'lar ve sorumlular: [is-listesi.md](is-listesi.md)
- Kurulum: [yerel-ortam.md](yerel-ortam.md)

> **Durum:** Aşağıdaki ortak kararlar öneridir; bu dosyanın PR'ı onaylanınca kesinleşir. İtirazı olan PR'a yorum yazar.

## Ortak kararlar

### Kapsam

| Konu | Karar |
| --- | --- |
| Roller | Yalnızca `USER` ve `ORGANIZER`. Sunumdaki admin rolü ilk sürümde yok |
| Rezervasyon | PostgreSQL ile; Redis yok |
| Mesajlaşma | Kafka; RabbitMQ yok |
| event-service sorumlusu | Muhsin (sunumda Buket görünüyor) |
| Klasörler | Servisler depo kökünde, sözleşmeler `docs/` içinde |

Sunum veya Word taslağı bu depoyla çelişirse **depo geçerlidir**.

### Portlar

| Servis | Port |
| --- | --- |
| web-portal | 3000 |
| api-gateway | 8080 |
| identity-service | 8081 |
| event-service | 8082 |
| ticket-service | 8083 |
| order-service | 8084 |
| payment-service | 8085 |
| notification-service | 8086 |

### Uçlar

- Her servis tam yolu sunar: `/api/v1/auth/login`, `/api/v1/events` gibi. Gateway yolu kırpmaz, olduğu gibi iletir.
- Sağlık ucu `/actuator/health`, token istemez.
- Hata gövdesi her serviste aynıdır: `{ "code": "...", "message": "...", "correlationId": "..." }`

| Durum | `code` |
| --- | --- |
| `400` geçersiz alan | `VALIDATION` |
| `401` token yok, geçersiz veya süresi dolmuş | `UNAUTHORIZED` |
| `401` hatalı e-posta veya parola | `BAD_CREDENTIALS` |
| `403` rol veya sahiplik uymuyor | `FORBIDDEN` |
| `404` etkinlik yok | `EVENT_NOT_FOUND` |
| `404` sipariş yok | `ORDER_NOT_FOUND` |
| `404` ödeme oturumu hazır değil veya kapatıldı | `SESSION_NOT_FOUND` |
| `404` böyle bir adres yok (gateway) | `NOT_FOUND` |
| `409` kayıtlı e-posta | `EMAIL_TAKEN` |
| `500` beklenmeyen hata | `INTERNAL_ERROR` |
| `503` servis kapalı veya yanıt vermiyor (gateway) | `SERVICE_UNAVAILABLE` |

### Kimlik ve token

| Konu | Karar |
| --- | --- |
| Token | RS256 JWT, 1 saat geçerli, `Authorization: Bearer <token>` |
| Alanlar | `sub` (kullanıcı UUID'si), `email`, `role` (tek değer: `USER` veya `ORGANIZER`), `exp` |
| Açık anahtar | `http://localhost:8081/.well-known/jwks.json` (Compose içinde `http://identity-service:8081/...`) |
| Parola | En az 8 karakter, en çok 72 bayt; BCrypt ile saklanır |
| E-posta | Küçük harfe çevrilir, benzersizdir |
| İmza anahtarı | Ortam değişkeniyle verilir, depoya yazılmaz |

- Kullanıcı kimliğini istek gövdesinden değil, **token'daki `sub` alanından** alın.
- Rol tek başına yetmez; sahiplik kontrolünü (`organizerId`, `userId`) her servis kendisi yapar.
- Kopyalanabilir Spring güvenlik ayarı ve adımları IDN-04 PR'ındaki `docs/guvenlik-ayari.md` dosyasında.

### Java servisleri

Örnek iskelet: `identity-service` (IDN-01).

- Java 21, Spring Boot 4.2.1, Maven (`./mvnw`), paket adı `com.egebilet.<servis>`.
- Şemayı Flyway yönetir (`src/main/resources/db/migration/V1__...sql`), `spring.jpa.hibernate.ddl-auto=validate`.
- Birleşmiş bir migration dosyası değiştirilmez; yeni bir `V2__...` eklenir.
- Testler Testcontainers ile gerçek PostgreSQL'de koşar; Docker açık olmalı.
- Her serviste `Dockerfile` bulunur. Adresler ortam değişkeniyle değişir (`SPRING_DATASOURCE_URL` gibi).

## İki günlük plan

Demo: **29 Aralık Salı 09.30**.

| Zaman | Hedef |
| --- | --- |
| 27 Aralık | Servis iskeletleri (`*-01`), kayıt ve giriş, gateway yönlendirme |
| 28 Aralık öğlene kadar | Token ve JWKS, gateway doğrulama, etkinlik uçları |
| 28 Aralık 18.00'e kadar | Birleştirme; vakit kalırsa sipariş mutlu yolu |
| 28 Aralık 20.00 | **Kod dondurma.** Eray sistemi baştan sona dener, sonra yalnızca hata düzeltilir |
| 29 Aralık 09.30 | Demo; herkes katkısını en az 1 dakika anlatır |

**1. Kesin hedef:** kayıt → giriş → gerçek token → organizatör etkinlik ekler (`201`) → normal kullanıcı denerse `403`.

**2. Yetişirse:** bilet türü → sipariş → sahte ödeme → QR biletli e-posta (yalnızca mutlu yol).

**3. Demo sonrası:** telafi, iade, süre dolması, outbox, tekrar deneme, yük testi, izleme.

Demo için mesaj Kafka'ya doğrudan gönderilebilir, outbox sonra eklenir. EVT-03, TCK-04, ORD-03 ve PAY-03 bu yüzden MSG-02'yi beklemez.

Bağımlılık bitmediyse beklemeyin; bu dosyadaki sözleşmeye göre sahte yanıtla ilerleyin. 2 saatten uzun takılan, issue'ya `engelli` etiketi ekler ve gruba yazar.

## Branch, inceleme ve birleştirme

Kişi başına değil, **issue başına** bir branch açılır.

```text
issue → branch → PR → eşin incelemesi → main
```

1. Projects panosunda issue'yu **Sürüyor** yap, kendini `Assignee` olarak ekle.
2. Güncel `main`'den branch aç: `<issue no>-<id>-<kısa-ad>`, örneğin `8-idn-01-servis-iskeleti`.
3. Küçük commit'ler at; mesaj issue kimliğiyle başlar: `IDN-01 · Kullanıcı tablosu eklendi`.
4. PR aç: başlık `IDN-01 · Servis iskeleti`, açıklamada `Closes #8`. Panoda **İncelemede** olur.
5. İnceleme eşin onaylar, PR `main`'e birleşir, branch silinir.

| Değişiklik | Kim onaylar |
| --- | --- |
| Kendi servisin | İnceleme eşin |
| Ortak dosyalar: `docs/mimari-akis.md`, `docs/ekip-rehberi.md`, `docker-compose.yml`, `infra/`, `.github/` | Eray |

İnceleme eşleri: Berkay ↔ Kağan, Ahmet Emre ↔ Buket, Eray ↔ Muhsin, Melisa ↔ Vesile.

`main`'e doğrudan push yapılmaz. Başkasının klasöründe değişiklik gerekiyorsa önce sahibine yazılır.

## Takip ve raporlama

Ayrı bir rapor tutulmaz; rapor GitHub kayıtlarından çıkar.

| Raporda gereken | Kaynağı |
| --- | --- |
| Kim ne yaptı | Issue `Assignee`, PR yazarı ve inceleyeni |
| Ne zaman bitti | Issue kapanış tarihi |
| Çalıştığının kanıtı | PR'daki test çıktısı ve ekran görüntüsü |
| Neden böyle yaptık | Bu dosyadaki kararlar ve `mimari-akis.md` |

- **[Projects panosu](https://github.com/orgs/EgeBilet/projects/1):** `Status` (Yapılacak, Sürüyor, İncelemede, Bitti), `Hedef`, `Sorumlu`, `Sıra` ve `Puan` alanları. Pano görünümü günlük iş, tablo görünümü rapor içindir.
- **Hedef alanı:** `1 · Demo`, `2 · Yetişirse`, `3 · Demo sonrası`. İki günlük plandaki gruplarla aynıdır.
- **Gün sonu notu:** grupta kişi başı üç satır: biten, sıradaki, engel.
- Bu dosya her PR'da değil, **yalnızca ortak bir karar değişince** güncellenir. İlerleme panoda, servise özel bilgi servisin kendi README'sinde durur.

## Yapay zekâ asistanıyla çalışırken

Claude Code bu dosyayı kökteki `CLAUDE.md` üzerinden kendiliğinden okur. Başka bir araç kullanıyorsan bu dosyayı ve `mimari-akis.md`'yi sohbete ekle.

Örnek başlangıç:

```text
docs/ekip-rehberi.md ve docs/mimari-akis.md dosyalarını oku. EVT-01 issue'sunu yapacağım.
Kabul kriterlerine göre planını söyle, sonra yalnızca event-service klasöründe çalış.
```

- Asistan yalnızca senin servis klasöründe çalışsın; sözleşmeyi kendiliğinden değiştirmesin.
- Kodu anlamadan PR açma; demoda kendi katkını sen anlatacaksın.
- Testleri çalıştır, sonucu PR'a yaz.
- Parola, anahtar ve token'ı ne depoya ne sohbete yaz.
