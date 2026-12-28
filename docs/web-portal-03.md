# Kayıt ve giriş ekranları (WEB-03)

Sözleşmeler: [mimari-akis.md](mimari-akis.md). Çalıştırma ve klasör yapısı: [web-portal-02.md](web-portal-02.md).

> **Not:** Ekranlar şu an **statik veriyle** çalışır ve ağ isteği atmaz. Backend hazır olunca API'ye geçirilmelidir: [aşağıdaki nota](#backend-hazır-olunca-statik-veriden-apiye-geçiş) bakın.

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
| `src/auth/service/staticAuthService.ts` | Statik veri (geçici) |
| `src/auth/service/apiAuthService.ts` | `/auth/register` ve `/auth/login` çağrıları |
| `src/auth/service/index.ts` | Hangisinin kullanılacağını seçer |

Ekranlar veri kaynağını bilmez. İki servis de başarısızlıkta aynı `ApiError` sınıfını fırlatır.

## Statik veriyle deneme

| Senaryo | Nasıl |
| --- | --- |
| Başarılı giriş | `user@egebilet.test` veya `organizator@egebilet.test`, parola `mock-parola` |
| `401` | Yanlış parola yazın |
| `409` | `user@egebilet.test` ile kayıt olmayı deneyin |

Yeni kayıtlar `sessionStorage` içinde tutulur ve sekme kapanınca silinir. Üretilen token imzasızdır; gerçek gateway bunu kabul etmez.

## Backend hazır olunca: statik veriden API'ye geçiş

Identity uçları (IDN-02, token için IDN-03) tamamlanınca ekranlar statik veriden dinamik yapıya dönüştürülmeli ve API ile haberleşmelidir.

- [ ] `web-portal/.env.development` içindeki `NEXT_PUBLIC_AUTH_SOURCE=static` satırını `api` yapın (ayar hiç yoksa da `api` kullanılır).
- [ ] Gerçek gateway için [web-portal-02.md](web-portal-02.md#gerçek-gateway-ile-çalıştırma) adımlarını uygulayın.
- [ ] Gerçek yanıtlarla deneyin: kayıt `201`, giriş `200`, hatalı parola `401`, kayıtlı e-posta `409`, geçersiz alan `400`.
- [ ] Token'da `sub`, `email`, `role`, `exp` alanlarının geldiğini doğrulayın.
- [ ] Parola kuralını Identity servisindekiyle eşitleyin (`src/auth/validation.ts`).
- [ ] `staticAuthService.ts` dosyasını, testlerini ve `NEXT_PUBLIC_AUTH_SOURCE` ayarını silin; `service/index.ts` doğrudan `apiAuthService` versin.
