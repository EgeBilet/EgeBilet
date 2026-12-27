# Servisler için güvenlik ayarı (IDN-04)

Event, Ticket, Order ve Payment servislerinin token doğrulaması için kopyalanabilir ayar. Token sözleşmesi: [mimari-akis.md](mimari-akis.md#güvenlik).

## Kurulum

**1.** `pom.xml` içine ekle:

```xml
<dependency>
	<groupId>org.springframework.boot</groupId>
	<artifactId>spring-boot-starter-security-oauth2-resource-server</artifactId>
</dependency>
```

**2.** `application.properties` içine ekle:

```properties
spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:8081/.well-known/jwks.json
```

Compose içinde ortam değişkeniyle değişir:
`SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_JWK_SET_URI=http://identity-service:8081/.well-known/jwks.json`

**3.** [SecurityConfig.java](../identity-service/src/test/java/com/egebilet/ornek/SecurityConfig.java) dosyasını servisine kopyala ve paket adını değiştir. Dosya identity-service testlerinde sınanır.

**4.** "Servisin uçları" bölümünü kendi uçlarınla değiştir:

| Servis | Kurallar |
| --- | --- |
| Event | `GET /api/v1/events`, `GET /api/v1/events/*` açık; `POST /api/v1/events` → `hasRole("ORGANIZER")` |
| Ticket | `GET /api/v1/events/*/ticket-types` açık; aynı adrese `POST` → `hasRole("ORGANIZER")`; `GET /api/v1/tickets/me` → `hasRole("USER")` |
| Order | `POST /api/v1/orders` → `hasRole("USER")`; `GET /api/v1/orders/*` için kural yazma, `authenticated()` yeterli |
| Payment | `POST /api/v1/payments/webhook` açık (sağlayıcı imzası serviste doğrulanır); session ucu için `authenticated()` yeterli |

Açık uçları her zaman HTTP yöntemiyle birlikte yaz; yoksa `POST` da açılır.

## Kullanıcıyı okuma

```java
@PostMapping("/api/v1/events")
EventResponse create(@AuthenticationPrincipal Jwt user, @Valid @RequestBody CreateEventRequest request) {
	UUID organizerId = UUID.fromString(user.getSubject());
	String email = user.getClaimAsString("email");
	// ...
}
```

- Kullanıcı kimliğini istek gövdesinden veya adresten alma.
- Rol tek başına yetmez. Kaydın sahibini serviste karşılaştır (`order.userId` ile `sub`), uymuyorsa `403` dön.

## Yanıtlar

| Durum | Yanıt |
| --- | --- |
| Token yok, bozuk, imzası yanlış veya süresi dolmuş | `401` `UNAUTHORIZED` |
| Rol uymuyor | `403` `FORBIDDEN` |

- Açık bir uca **geçersiz** token gönderilirse yine `401` döner; token hiç yoksa çalışır.
- Süre kontrolünde 60 saniyelik saat farkı payı vardır.

## Kendi testinde sahte kullanıcı

Identity servisinin çalışması gerekmez (`spring-boot-starter-security-oauth2-resource-server-test`, test kapsamı):

```java
mvc.perform(post("/api/v1/events")
	.with(jwt().jwt(token -> token.subject("6f1c1a52-0000-4000-8000-000000000001"))
		.authorities(new SimpleGrantedAuthority("ROLE_ORGANIZER"))))
```

## Elle deneme

```bash
TOKEN=$(curl -s localhost:8081/api/v1/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"...","password":"..."}' | sed -E 's/.*"accessToken":"([^"]+)".*/\1/')
curl -i -X POST localhost:8082/api/v1/events -H "Authorization: Bearer $TOKEN"
```

Identity yeniden başlayınca her istek `401` alıyorsa imza anahtarı değişmiştir: yeniden giriş yap ya da `IDENTITY_JWT_PRIVATE_KEY` tanımla.
