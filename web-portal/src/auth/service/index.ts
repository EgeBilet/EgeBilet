import { apiAuthService } from './apiAuthService';
import type { AuthService } from './types';

/** Ekranların kullandığı kimlik servisi. */
export const authService: AuthService = apiAuthService;

export type { AuthService, NewAccount } from './types';
