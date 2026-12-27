# payment-service

Ödeme kaydı ve sağlayıcı referansı. Sorumlu: Kağan Eşbah. Port: 8085.

Kart bilgisi saklanmaz; kart yalnızca sağlayıcının sayfasında girilir.

```bash
docker compose up -d postgres      # depo kökünde
cd payment-service
./mvnw spring-boot:run             # http://localhost:8085/actuator/health
./mvnw verify                      # testler; Docker açık olmalı
```
