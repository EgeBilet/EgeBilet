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
