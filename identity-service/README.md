# identity-service

Kullanıcı, rol ve token. Sorumlu: Berkay Uygur. Port: 8081.

```bash
docker compose up -d postgres      # depo kökünde
cd identity-service
./mvnw spring-boot:run             # http://localhost:8081/actuator/health
./mvnw verify                      # testler; Docker açık olmalı
```

| Uç | İstek | Yanıt | Hatalar |
| --- | --- | --- | --- |
| `POST /api/v1/auth/register` | `email`, `password`, `role` | `201` `userId` | `400`, `409` |
| `POST /api/v1/auth/login` | `email`, `password` | `200` `accessToken`, `expiresIn` | `400`, `401` |

Swagger arayüzü: http://localhost:8081/swagger-ui.html
