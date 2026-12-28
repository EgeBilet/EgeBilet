import type { Credentials, LoginResponse, Role } from '../../api/types';

export type NewAccount = Credentials & { role: Role };

/**
 * Kimlik işlemlerinin tek sözleşmesi (docs/mimari-akis.md: /auth/register, /auth/login).
 * Ekranlar yalnızca bunu bilir. Başarısızlıkta ApiError fırlatılır: 401 hatalı parola, 409 kayıtlı e-posta.
 */
export interface AuthService {
  register(account: NewAccount): Promise<{ userId: string }>;
  login(credentials: Credentials): Promise<LoginResponse>;
}
