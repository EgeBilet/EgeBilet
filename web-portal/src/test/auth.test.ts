import { afterEach, describe, expect, it } from 'vitest';
import { createStaticAuthService } from '../auth/service/staticAuthService';
import { authLink } from '../auth/redirect';
import { decodeSession } from '../auth/token';
import { validateLogin, validateRegister } from '../auth/validation';

afterEach(() => sessionStorage.clear());

describe('alan doğrulama', () => {
  it('boş ve geçersiz alanları bildirir', () => {
    expect(Object.keys(validateLogin({ email: '', password: '' }))).toEqual(['email', 'password']);
    expect(validateLogin({ email: 'a@b', password: 'x' })).toHaveProperty('email');
  });

  it('parola uzunluğunu yalnızca kayıtta denetler', () => {
    const short = { email: 'a@b.com', password: '1234567' };
    expect(validateLogin(short)).toEqual({});
    expect(validateRegister({ ...short, passwordConfirm: short.password })).toHaveProperty('password');
    expect(validateRegister({ ...short, password: '12345678', passwordConfirm: '12345678' })).toEqual({});
    expect(validateRegister({ ...short, password: '12345678', passwordConfirm: '12345679' })).toHaveProperty('passwordConfirm');
    // 37 adet "ş" = 74 bayt
    expect(validateRegister({ ...short, password: 'ş'.repeat(37), passwordConfirm: 'ş'.repeat(37) })).toHaveProperty('password');
  });
});

describe('statik kimlik servisi', () => {
  const service = createStaticAuthService(0);
  const account = { email: 'yeni@egebilet.test', password: 'mock-parola', role: 'ORGANIZER' as const };

  it('kayıt olan kullanıcı seçtiği rolle giriş yapar', async () => {
    const { userId } = await service.register(account);
    const { accessToken } = await service.login(account);
    expect(decodeSession(accessToken)).toMatchObject({ userId, email: account.email, role: 'ORGANIZER' });
  });

  it('kayıtlı e-postada 409 verir (büyük/küçük harf fark etmez)', async () => {
    await expect(service.register({ ...account, email: 'USER@egebilet.test' })).rejects.toMatchObject({ status: 409 });
    await service.register(account);
    await expect(service.register(account)).rejects.toMatchObject({ status: 409 });
  });

  it('hatalı parolada ve bilinmeyen e-postada 401 verir', async () => {
    await expect(service.login({ email: 'user@egebilet.test', password: 'yanlis' })).rejects.toMatchObject({ status: 401 });
    await expect(service.login(account)).rejects.toMatchObject({ status: 401 });
  });
});

describe('giriş/kayıt bağlantısı', () => {
  it('dönüş adresini korur', () => {
    expect(authLink('/register', null)).toBe('/register');
    expect(authLink('/login', '/orders/1?x=2')).toBe('/login?from=%2Forders%2F1%3Fx%3D2');
  });
});
