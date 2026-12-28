# Kayıt ve giriş ekranları (WEB-03)

Sözleşmeler: [mimari-akis.md](mimari-akis.md). Çalıştırma ve klasör yapısı: [web-portal-02.md](web-portal-02.md).

Ekranlar gateway üzerinden identity-service ile haberleşir: `POST /api/v1/auth/register` ve `/login`.

## Ekranlar

| Adres | Alanlar | Başarılı olunca |
| --- | --- | --- |
| `/register` | e-posta, parola, parola tekrarı, hesap türü (`USER` / `ORGANIZER`) | `/login` adresine gider, "Hesabın oluşturuldu" mesajı çıkar |
| `/login` | e-posta, parola | Gelinen adrese (`from`), yoksa ana sayfaya döner |

## Haller

| Hal | Ekranda |
| --- | --- |
| Alan doğrulama | Hata ilgili alanın altında, imleç ilk hatalı alanda |
| Oturum açıkken `/login` veya `/register` | Dönüş adresine, yoksa ana sayfaya gidilir |
| Kayıt zaman aşımına uğrayıp tekrar denenince `409` | Parola tutuyorsa oturum açılır |
| Gönderim sürüyor | Buton kapalı, "Giriş yapılıyor…" / "Kaydediliyor…" |
| Hatalı parola (`401`) | "E-posta veya parola hatalı." |
| Kayıtlı e-posta (`409`) | E-posta alanının altında "Bu e-posta zaten kayıtlı." |
| Diğer hatalar (`400`, ağ) | Formun üstünde ortak hata kutusu |

Parola kuralı (kayıtta en az 8 karakter, en çok 72 bayt) sözleşmede yoktur; web tarafında öneri olarak seçildi.

## Mimari

| Dosya | Görevi |
| --- | --- |
| `src/app/login`, `src/app/register` | Yalnızca ekran |
| `src/auth/useAuthForm.ts` | Ortak form akışı: doğrula, gönder, hatayı göster, çift gönderimi engelle |
| `src/auth/validation.ts` | Alan doğrulama kuralları |
| `src/auth/GuestOnly.tsx` | Oturum açıkken giriş ve kayıt sayfalarından yönlendirir |
| `src/components/PasswordField.tsx` | Gösterilip gizlenebilen parola alanı |
| `src/auth/AuthContext.tsx` | Oturum: `login`, `register`, `logout` |
| `src/auth/service/types.ts` | `AuthService` sözleşmesi |
| `src/auth/service/apiAuthService.ts` | `/auth/register` ve `/auth/login` çağrıları |
| `src/auth/service/index.ts` | Ekranların kullandığı servisi verir |

Ekranlar veri kaynağını bilmez; başarısızlıkta `ApiError` fırlatılır.

## Yerelde çalıştırma

Depo kökünde, üç ayrı terminalde:

```bash
docker compose up -d postgres
cd identity-service && SPRING_PROFILES_ACTIVE=local ./mvnw spring-boot:run
```

```bash
cd api-gateway && ./mvnw spring-boot:run
```

```bash
cd web-portal && npm run dev
```

`local` profili `user@egebilet.test` ve `organizator@egebilet.test` hesaplarını açar (parola `mock-parola`).

## Kaynak seçimi

`NEXT_PUBLIC_AUTH_SOURCE` yalnızca mock açıkken (`NEXT_PUBLIC_USE_MOCKS=true`) etkilidir.

| Değer | Kayıt ve giriş | Diğer uçlar |
| --- | --- | --- |
| `api` (varsayılan) | Gerçek gateway | Mock |
| `mock` | Mock (MSW) | Mock |

Mock açılan token imzasızdır; gerçek gateway bunu kabul etmez. Mock kapalıyken her istek gateway'e gider.
