# api-gateway

Web portalın tek giriş noktası: isteği yoluna göre doğru servise iletir. İş kuralı ve veri içermez. Sorumlu: Melisa Ronay Seven. Port: 8080.

Gereken: Java 21. Veritabanı, Kafka ve Docker gerekmez.

```bash
cd api-gateway
./mvnw spring-boot:run   # http://localhost:8080/actuator/health
./mvnw verify            # testler
```

Windows'ta `./mvnw` yerine `.\mvnw.cmd` kullanılır.

## Yönlendirme

Kurallar `src/main/resources/application.yml` içindedir ve yukarıdan aşağıya ilk eşleşen kazanır. Yol değiştirilmeden iletilir.

| Yol | Servis | Adresi değiştiren değişken |
| --- | --- | --- |
| `/api/v1/auth/**` | identity | `IDENTITY_SERVICE_URL` |
| `/api/v1/events/*/ticket-types` | ticket | `TICKET_SERVICE_URL` |
| `/api/v1/events/**` | event | `EVENT_SERVICE_URL` |
| `/api/v1/tickets/**` | ticket | `TICKET_SERVICE_URL` |
| `/api/v1/orders/**` | order | `ORDER_SERVICE_URL` |
| `/api/v1/payments/**` | payment | `PAYMENT_SERVICE_URL` |

Değişken yoksa servisler `localhost` ve kendi portlarında aranır. Compose içinde örnek: `EVENT_SERVICE_URL=http://event-service:8082`.

## CORS ve hatalar

- Tarayıcıdan yalnızca web portal çağırabilir: `http://localhost:3000` (`WEB_PORTAL_URL` ile değişir).
- Servis kapalıysa veya 5 saniyede yanıt vermezse `503` `SERVICE_UNAVAILABLE`, bilinmeyen yolda `404` `NOT_FOUND` döner. Gövde ortak hata biçimindedir.
- Servislerin kendi hata yanıtları değiştirilmeden iletilir.
