# event-service

Etkinlik bilgilerinin sahibi: ad, tarih, mekân, açıklama ve organizatör. Fiyat ve stok tutmaz (ticket-service).

Gereken: Java 21 ve Docker.

```bash
./mvnw spring-boot:run   # yerelde açar; PostgreSQL'in çalışıyor olması gerekir
./mvnw verify            # derler ve testleri çalıştırır; veritabanını Testcontainers açar
```

- **Port:** `8082`, sağlık ucu: http://localhost:8082/actuator/health
- **Veritabanı:** `event_db`, kullanıcı `event`. Farklı bir adres için `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` ve `SPRING_DATASOURCE_PASSWORD` kullanılır.
- **Şema:** `src/main/resources/db/migration` altındaki Flyway dosyaları. Birleşmiş bir dosya değiştirilmez, yenisi eklenir.
- **Token:** `POST` için identity-service'in açık anahtarı `http://localhost:8081/.well-known/jwks.json` adresinden alınır. Adres `SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_JWK_SET_URI` ile değişir.

| Uç | Yetki | İstek | Yanıt | Hatalar |
| --- | --- | --- | --- | --- |
| `GET /api/v1/events` | açık | - | `200` [`id`, `title`, `startsAt`, `venue`], tarihe göre sıralı | - |
| `GET /api/v1/events/{id}` | açık | - | `200` `id`, `title`, `startsAt`, `venue`, `description` | `404` |
| `POST /api/v1/events` | `ORGANIZER` | `title`, `startsAt`, `venue`, `description` (hepsi zorunlu) | `201` `id` | `400`, `401`, `403` |

Swagger arayüzü: http://localhost:8082/swagger-ui.html
