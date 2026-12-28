# ticket-service

Bilet türü, stok, rezervasyon ve bilet kodu. Sorumlu: Buket Uğurlu. Port: 8083.

```bash
docker compose up -d postgres      # depo kökünde
cd ticket-service
./mvnw spring-boot:run             # http://localhost:8083/actuator/health
./mvnw verify                      # testler; Docker açık olmalı
```

Tablolar `src/main/resources/db/migration/` altındaki Flyway dosyalarıyla kurulur:
`event_copy`, `ticket_type`, `reservation`, `ticket`, `processed_message`, `outbox`.