# payment-service

Ödeme kaydı ve sağlayıcı referansı. Sorumlu: Kağan Eşbah. Port: 8085.

Kart bilgisi saklanmaz; kart yalnızca sağlayıcının sayfasında girilir.

```bash
docker compose up -d               # depo kökünde; PostgreSQL ve Kafka
cd payment-service
./mvnw spring-boot:run -Dspring-boot.run.profiles=fake   # http://localhost:8085/actuator/health
./mvnw verify                      # testler; Docker açık olmalı
```

## Sahte sağlayıcı

`fake` profili gerçek sağlayıcının yerine geçer; para çekilmez, kart bilgisi istenmez. Profil verilmezse servis açılmaz, böylece sahte ödeme yanlışlıkla kullanılmaz.

http://localhost:8085/fake-provider adresinde deneme ödemesi aç, **Ödeme başarılı** veya **Ödeme başarısız** düğmesine bas. Sonuçlanan ödeme bir daha değişmez.

Sonuç `payment.events` topic'ine `PaymentSucceeded` veya `PaymentFailed` olarak yazılır.

## iyzico (sandbox)

Depo kökündeki `.env` dosyasına sandbox anahtarlarını yaz (git'e girmez), sonra `iyzico` profiliyle aç:

```bash
IYZICO_API_KEY=...
IYZICO_SECRET_KEY=...

./mvnw spring-boot:run -Dspring-boot.run.profiles=iyzico
```

iyzico alıcının ad, kimlik no ve adresini ister; sandbox'a sabit test bilgisi gönderilir.

## Ödeme oturumu

- `payment.commands` topic'inden `CreatePayment` ve `CancelPayment` okunur.
- `GET /api/v1/payments/{orderId}/session` ödeme adresini yalnızca sipariş sahibine verir. Oturum hazır değilse, kapatıldıysa veya süresi dolduysa `404` döner.
- iyzico'da açık formu kapatan bir işlem bulunamadı; iptalde adres artık verilmez. Geç gelen ödeme de `PaymentSucceeded` olarak bildirilir; Order iadeyi başlatır (PAY-05).
- Tutar 0 ise (ücretsiz bilet) ödeme sayfası açılmaz; ödeme hemen `SUCCEEDED` olur ve `PaymentSucceeded` gönderilir.
- İşlenemeyen mesaj 1, 2, 4 saniye arayla yeniden denenir, sonra `payment.commands.dlt` topic'ine yazılır.

## Ödeme sonucu ve webhook

iyzico, ödeme sonucunu `POST /api/v1/payments/webhook` ucuna bildirir:

1. `X-IYZ-SIGNATURE-V3` imzası doğrulanır; yanlış veya eksikse `400`.
2. Sonuç bildirimden okunmaz, iyzico'ya sorulur.
3. Durum ve `PaymentSucceeded` mesajı aynı veritabanı işleminde yazılır, sonra `200` dönülür. Hata olursa iyzico bildirimi yeniden gönderir.
4. `OutboxPublisher` mesajı saniyede bir Kafka'ya gönderir; Kafka kapalıysa mesaj bekler.

Reddedilen tek kart denemesi `PaymentFailed` üretmez, kullanıcı aynı sayfada yeniden deneyebilir. Süre dolarsa siparişi Order kapatır.

### Yerelde webhook alma

iyzico `localhost` adresine ulaşamaz; geçici bir tünel gerekir.

```bash
brew install cloudflared
cloudflared tunnel --url http://localhost:8085
```

1. Komutun verdiği `https://....trycloudflare.com` adresinin sonuna `/api/v1/payments/webhook` ekle.
2. Sandbox panelinde üye işyeri ayarlarındaki bildirim adresi alanına yaz.
3. İmza özelliğini iyzico istek üzerine açar. Açılana kadar `.env` içine `IYZICO_SIGNATURE_REQUIRED=false` yazılabilir; yanlış imza yine reddedilir, sonuç yine iyzico'ya sorulur.

Tünel açıkken servis internetten erişilebilir; işin bitince `Ctrl + C` ile kapat.
