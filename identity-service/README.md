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

## Token ve anahtar

- Token RS256 imzalıdır, 1 saat geçerlidir; `sub`, `email`, `role` taşır.
- Açık anahtar: `GET /.well-known/jwks.json`. Token başlığındaki `kid` ile eşleşir.
- Özel anahtar `IDENTITY_JWT_PRIVATE_KEY` ortam değişkeninden okunur (Base64 PKCS#8).

| Değişken | Yeniden başlatınca |
| --- | --- |
| Boş | Yeni anahtar üretilir, **eski token'lar geçersiz olur**; kullanıcı yeniden giriş yapar |
| Dolu | Anahtar ve `kid` aynı kalır, token'lar süreleri dolana kadar geçerlidir |

Anahtar üretme (çıktıyı yalnızca git'e girmeyen `.env` dosyasında sakla):

```bash
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -outform DER | base64 | tr -d '\n'
```

## Demo hesapları

`local` profiliyle açılınca `user@egebilet.test` (`USER`) ve `organizator@egebilet.test` (`ORGANIZER`) oluşur. Parola web-portal'daki örnek hesaplarla aynıdır (`DemoUsers.java`). Başka profilde açılmaz.

```bash
SPRING_PROFILES_ACTIVE=local ./mvnw spring-boot:run
```
