# identity-service

Kullanıcı, rol ve token. Sorumlu: Berkay Uygur. Port: 8081.

```bash
docker compose up -d postgres      # depo kökünde
cd identity-service
./mvnw spring-boot:run             # http://localhost:8081/actuator/health
./mvnw verify                      # testler; Docker açık olmalı
```
