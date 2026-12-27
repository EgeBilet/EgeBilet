import { apiAuthService } from './apiAuthService';
import { createStaticAuthService } from './staticAuthService';
import type { AuthService } from './types';

/** Veri kaynağının seçildiği tek yer. Ayar verilmezse gerçek API kullanılır. */
export const authService: AuthService =
  process.env.NEXT_PUBLIC_AUTH_SOURCE === 'static' ? createStaticAuthService() : apiAuthService;

export type { AuthService, NewAccount } from './types';
