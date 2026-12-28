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

Sonucun `PaymentSucceeded` / `PaymentFailed` olarak Kafka'ya yazılması PAY-04'te eklenir.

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
- iyzico'da açık formu kapatan bir işlem bulunamadı; iptalde adres artık verilmez. Geç gelen ödeme PAY-04 ve PAY-05'te iade edilir.
- İşlenemeyen mesaj 1, 2, 4 saniye arayla yeniden denenir, sonra `payment.commands.dlt` topic'ine yazılır.
