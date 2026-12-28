import { act, cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import type { ReactNode } from 'react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from '../api/errors';
import { LoginForm } from '../app/login/LoginForm';
import { RegisterForm } from '../app/register/RegisterForm';
import { AuthProvider, useAuth } from '../auth/AuthContext';
import { GuestOnly } from '../auth/GuestOnly';
import { RequireAuth } from '../auth/RequireAuth';
import { tokenStore } from '../auth/token';
import { Footer } from '../components/Footer';
import { mockToken } from '../mocks/token';

const router = vi.hoisted(() => ({ replace: vi.fn() }));
const service = vi.hoisted(() => ({ login: vi.fn(), register: vi.fn() }));
const page = vi.hoisted(() => ({ search: '' }));

vi.mock('next/navigation', () => ({
  useRouter: () => router,
  usePathname: () => '/tickets',
  useSearchParams: () => new URLSearchParams(page.search),
}));
vi.mock('../auth/service', () => ({ authService: service }));

const user = { userId: 'u-1', email: 'user@egebilet.test', role: 'USER' as const };
const loggedIn = (role: 'USER' | 'ORGANIZER' = 'USER') => tokenStore.set(mockToken({ ...user, role }));
const show = (ui: ReactNode) => render(<AuthProvider>{ui}</AuthProvider>);
const type = (label: string, value: string) => fireEvent.change(screen.getByLabelText(label, { selector: 'input' }), { target: { value } });
const press = (name: string) => fireEvent.click(screen.getByRole('button', { name }));
const fillRegister = () => {
  type('E-posta', user.email);
  type('Parola', 'mock-parola');
  type('Parola (tekrar)', 'mock-parola');
};

beforeEach(() => {
  vi.resetAllMocks();
  page.search = '';
});
afterEach(() => {
  cleanup();
  sessionStorage.clear();
  vi.useRealTimers();
});

describe('giriş formu', () => {
  it('boş gönderimde istek atmaz', () => {
    show(<LoginForm />);
    press('Giriş yap');
    expect(screen.getByText('E-posta adresini yaz.')).toBeTruthy();
    expect(service.login).not.toHaveBeenCalled();
  });

  it('gönderim sürerken buton kapalıdır, 401 sonrası açılır', async () => {
    let fail!: (error: unknown) => void;
    service.login.mockReturnValue(new Promise((_, reject) => (fail = reject)));
    show(<LoginForm />);
    type('E-posta', user.email);
    type('Parola', 'yanlis');
    press('Giriş yap');
    const button = screen.getByRole('button', { name: 'Giriş yapılıyor…' }) as HTMLButtonElement;
    fireEvent.submit(button.closest('form')!);
    expect(button.disabled).toBe(true);
    expect(service.login).toHaveBeenCalledOnce();

    await act(async () => fail(new ApiError(401, 'BAD_CREDENTIALS', 'x')));
    expect(screen.getByRole('alert').textContent).toBe('E-posta veya parola hatalı.');
    expect((screen.getByRole('button', { name: 'Giriş yap' }) as HTMLButtonElement).disabled).toBe(false);
  });

  it('parolayı gösterip gizler', () => {
    show(<LoginForm />);
    const input = screen.getByLabelText('Parola', { selector: 'input' }) as HTMLInputElement;
    press('Parola: Göster');
    expect(input.type).toBe('text');
    press('Parola: Gizle');
    expect(input.type).toBe('password');
  });

  it('başarılı girişte dönüş adresine gider', async () => {
    page.search = 'from=%2Ftickets';
    service.login.mockResolvedValue({ accessToken: mockToken(user), expiresIn: 3600 });
    show(<GuestOnly><LoginForm /></GuestOnly>);
    type('E-posta', user.email);
    type('Parola', 'mock-parola');
    press('Giriş yap');
    await waitFor(() => expect(router.replace).toHaveBeenCalledWith('/tickets'));
  });
});

describe('giriş yapmış kullanıcı', () => {
  it('giriş sayfasında formu görmez, ana sayfaya gider', async () => {
    loggedIn();
    show(<GuestOnly><LoginForm /></GuestOnly>);
    await waitFor(() => expect(router.replace).toHaveBeenCalledWith('/'));
    expect(screen.queryByRole('button', { name: 'Giriş yap' })).toBeNull();
  });
});

describe('kayıt formu', () => {
  it('parolalar farklıysa istek atmaz', () => {
    show(<RegisterForm />);
    fillRegister();
    type('Parola (tekrar)', 'baska-parola');
    press('Kayıt ol');
    expect(screen.getByText('Parolalar aynı değil.')).toBeTruthy();
    expect(service.register).not.toHaveBeenCalled();
  });

  it('parola tekrarını sunucuya göndermez', async () => {
    service.register.mockResolvedValue({ userId: 'u-9' });
    show(<RegisterForm />);
    fillRegister();
    press('Kayıt ol');
    await waitFor(() => expect(router.replace).toHaveBeenCalledWith('/login?registered=1'));
    expect(service.register).toHaveBeenCalledWith({ email: user.email, password: 'mock-parola', role: 'USER' });
  });

  it('ilk denemede 409 alanın altında görünür, giriş denenmez', async () => {
    service.register.mockRejectedValue(new ApiError(409, 'EMAIL_TAKEN', 'x'));
    show(<RegisterForm />);
    fillRegister();
    press('Kayıt ol');
    expect(await screen.findByText('Bu e-posta zaten kayıtlı.')).toBeTruthy();
    expect(service.login).not.toHaveBeenCalled();
  });

  it('zaman aşımından sonraki 409 parola tutuyorsa oturum açar', async () => {
    service.register
      .mockRejectedValueOnce(new ApiError(0, 'NETWORK_ERROR', 'Sunucuya ulaşılamadı.'))
      .mockRejectedValueOnce(new ApiError(409, 'EMAIL_TAKEN', 'x'));
    service.login.mockResolvedValue({ accessToken: mockToken(user), expiresIn: 3600 });
    show(<GuestOnly><RegisterForm /></GuestOnly>);
    fillRegister();
    press('Kayıt ol');
    await screen.findByText('Sunucuya ulaşılamadı.');
    press('Kayıt ol');
    await waitFor(() => expect(router.replace).toHaveBeenCalledWith('/'));
  });
});

describe('korumalı sayfa', () => {
  const protectedPage = <RequireAuth role="USER"><p>gizli</p></RequireAuth>;

  it('misafiri sorgu kısmını koruyarak girişe gönderir', async () => {
    window.history.replaceState(null, '', '/tickets?a=1');
    show(protectedPage);
    await waitFor(() => expect(router.replace).toHaveBeenCalledWith('/login?from=%2Ftickets%3Fa%3D1'));
    expect(screen.queryByText('gizli')).toBeNull();
  });

  it('rolü uymayana içeriği göstermez', () => {
    loggedIn('ORGANIZER');
    show(protectedPage);
    expect(screen.getByRole('alert').textContent).toContain('yetkiniz yok');
  });
});

describe('oturum', () => {
  it('token süresi dolunca kapanır', () => {
    vi.useFakeTimers();
    tokenStore.set(mockToken(user, 60));
    const Status = () => <p>{useAuth().session ? 'açık' : 'kapalı'}</p>;
    show(<Status />);
    expect(screen.getByText('açık')).toBeTruthy();
    act(() => void vi.advanceTimersByTime(61_000));
    expect(screen.getByText('kapalı')).toBeTruthy();
    expect(tokenStore.get()).toBeNull();
  });
});

describe('alt menü', () => {
  it('Biletlerim yalnızca kullanıcıda görünür', () => {
    for (const [role, visible] of [[null, false], ['ORGANIZER', false], ['USER', true]] as const) {
      sessionStorage.clear();
      if (role) loggedIn(role);
      show(<Footer />);
      expect(!!screen.queryByRole('link', { name: 'Biletlerim' })).toBe(visible);
      cleanup();
    }
  });
});
