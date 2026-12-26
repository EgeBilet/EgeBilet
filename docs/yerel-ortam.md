# Yerel ortam rehberi

INF-01 ile eklenen ortak geliştirme ortamı: ne içerir, nasıl açılır, sorun çıkarsa ne yapılır. PR: [#47](https://github.com/EgeBilet/EgeBilet/pull/47).

Port, veritabanı, kullanıcı ve sürüm tabloları [README](../README.md#yerel-ortam) içindedir.

## Ne eklendi

Ortam yalnızca altyapıyı açar. İçinde servis kodu veya servis Dockerfile'ı yoktur; servisleri Compose'a INT-01 ekler.

| Bileşen | Ne işe yarar |
| --- | --- |
| PostgreSQL | Servis başına ayrı veritabanı ve kullanıcı |
| Kafka | Servisler arası mesajlar; 6 topic ve her biri için `.dlt` |
| `kafka-init` | Topic'leri oluşturup kapanan yardımcı konteyner |
| Mailpit | Gönderilen e-postaları dışarı yollamadan yakalar |

| Dosya | İçeriği |
| --- | --- |
| `docker-compose.yml` | Konteynerler, portlar, sağlık kontrolleri |
| `infra/postgres/init/01-veritabanlari.sh` | Veritabanlarını ve kullanıcıları oluşturur |
| `infra/kafka/create-topics.sh` | Topic'leri oluşturur |
| `.env.example` | Değiştirilebilir portlar ve yönetici kullanıcı |
| `.gitattributes` | `.sh` dosyalarını Windows'ta da LF satır sonuyla tutar |
| `.gitignore` | `.env` dosyasını repo dışında tutar |

## Nasıl açılır

**Gereken:** Git ve Docker Desktop. Docker Desktop açık olmalı. Windows'ta sanallaştırma (BIOS/UEFI) da açık olmalı.

```bash
git clone https://github.com/EgeBilet/EgeBilet.git
cd EgeBilet
docker compose up -d
```

İlk açılış imajları indirdiği için uzun sürer. `.env` dosyası gerekmez; yalnızca port değiştirmek için kullanılır.

### Çalıştığını kontrol et

```bash
docker compose ps -a
```

`postgres`, `kafka` ve `mailpit` için `healthy`, `kafka-init` için `Exited (0)` görünmelidir. `kafka-init` işini bitirip kapanır, bu bir hata değildir.

```bash
docker compose exec postgres psql -U egebilet -d postgres -c "\l"
docker compose exec kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list
```

İlki 6 servis veritabanını, ikincisi 12 topic'i listeler. Mailpit gelen kutusu: http://localhost:8025

### Durdur veya sıfırla

| Komut | Etkisi |
| --- | --- |
| `docker compose down` | Durdurur, veriler kalır |
| `docker compose down -v` | Durdurur, veritabanlarını ve Kafka mesajlarını **siler** |

## Servisini bağla

IDE'den çalışan bir servis için örnek (`order-service`):

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/order_db
spring.datasource.username=order
spring.datasource.password=order
spring.kafka.bootstrap-servers=localhost:9092
```

- Servis Compose içinde çalışacaksa adresler `postgres:5432` ve `kafka:19092` olur.
- E-posta gönderen servis `spring.mail.host=localhost` ve `spring.mail.port=1025` kullanır.
- `egebilet` yönetici kullanıcısıdır; servisler kullanmaz.

## Alınan kararlar

| Karar | Neden |
| --- | --- |
| Tüm servislerde Java 21 ve Spring Boot 4.2.1 | Tek sürüm; 4.2.1 kararlı (GA) sürümdür |
| Servis başına ayrı veritabanı kullanıcısı | Başka servisin veritabanına bağlantıyı PostgreSQL reddeder |
| Topic'ler otomatik oluşmaz | Yanlış yazılan topic adı sessizce yeni topic açmaz, hata verir |

## Sorun giderme

| Belirti | Çözüm |
| --- | --- |
| `failed to connect to the docker API` | Docker Desktop'ı aç, hazır olmasını bekle |
| `port is already allocated` | `.env.example` dosyasını `.env` adıyla kopyala, dolu portu değiştir, `docker compose up -d` çalıştır |
| Bir veritabanı veya kullanıcı yok | Betik yalnızca ilk kurulumda çalışır: `docker compose down -v`, sonra `docker compose up -d` (veriler silinir) |
| `postgres` kapanıyor, `kafka-init` hata veriyor (Windows) | Betikler CRLF kalmış; aşağıdaki adımları uygula |
| Başka bir hata | `docker compose logs postgres` veya `docker compose logs kafka-init` çıktısını gruba at |

### Windows'ta betikler CRLF kaldıysa

Yalnızca `.gitattributes` eklenmeden önce repoyu çekenlerde olur. `git pull` tek başına düzeltmez. Repo kökünde bir kez:

```bash
git pull
git rm -r --cached -q infra
git reset --hard
docker compose down -v
docker compose up -d
```

`git reset --hard` commit'lenmemiş değişiklikleri, `down -v` yerel verileri siler.

## Neler denendi

macOS (arm64) üzerinde boş veriyle kurulum, kullanıcıların yalnızca kendi veritabanına bağlanabilmesi, dört portun `.env` ile değişmesi ve `down` / `up` sonrası verilerin kalması denendi. Windows'un satır sonu ayarı macOS'ta taklit edilerek denendi.

Gerçek bir Windows makinesinde ve Linux'ta henüz denenmedi. Deneyen sonucu gruba yazsın.
