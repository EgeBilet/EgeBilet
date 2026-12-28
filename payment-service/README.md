# payment-service

Ödeme kaydı ve sağlayıcı referansı. Sorumlu: Kağan Eşbah. Port: 8085.

Kart bilgisi saklanmaz; kart yalnızca sağlayıcının sayfasında girilir.

```bash
docker compose up -d postgres      # depo kökünde
cd payment-service
./mvnw spring-boot:run -Dspring-boot.run.profiles=fake   # http://localhost:8085/actuator/health
./mvnw verify                      # testler; Docker açık olmalı
```

## Sahte sağlayıcı

`fake` profili gerçek sağlayıcının yerine geçer; para çekilmez, kart bilgisi istenmez. Profil verilmezse servis açılmaz, böylece sahte ödeme yanlışlıkla kullanılmaz.

http://localhost:8085/fake-provider adresinde deneme ödemesi aç, **Ödeme başarılı** veya **Ödeme başarısız** düğmesine bas. Sonuçlanan ödeme bir daha değişmez.

Sonucun `PaymentSucceeded` / `PaymentFailed` olarak Kafka'ya yazılması PAY-04'te eklenir.
