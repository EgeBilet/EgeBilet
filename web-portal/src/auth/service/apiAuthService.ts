import { api } from '../../api/endpoints';
import type { AuthService } from './types';

/** Gateway üzerinden Identity servisi. */
export const apiAuthService: AuthService = {
  register: (account) => api.register(account),
  login: (credentials) => api.login(credentials),
};
