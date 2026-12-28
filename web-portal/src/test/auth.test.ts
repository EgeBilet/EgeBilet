import { describe, expect, it } from 'vitest';
import { authLink } from '../auth/redirect';
import { validateLogin, validateRegister } from '../auth/validation';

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

describe('giriş/kayıt bağlantısı', () => {
  it('dönüş adresini korur', () => {
    expect(authLink('/register', null)).toBe('/register');
    expect(authLink('/login', '/orders/1?x=2')).toBe('/login?from=%2Forders%2F1%3Fx%3D2');
  });
});
