import { tokenStore } from '../auth/token';
import { ApiError, fallbackMessage } from './errors';

const BASE_URL: string = process.env.NEXT_PUBLIC_API_BASE_URL || '/api/v1';
const TIMEOUT_MS = 10_000;

let onUnauthorized: () => void = () => {};
/** 401 gelince ne yapılacağını AuthProvider belirler (girişe yönlendirme). */
export function setUnauthorizedHandler(handler: () => void) {
  onUnauthorized = handler;
}

export interface RequestOptions {
  method?: 'GET' | 'POST';
  body?: unknown;
  headers?: Record<string, string>;
  signal?: AbortSignal;
  /** Giriş ve kayıt: eski token gönderilmez, 401 gelince yönlendirme yapılmaz ("hatalı parola"). */
  anonymous?: boolean;
}

export async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { method = 'GET', body, signal, anonymous } = options;
  const headers: Record<string, string> = { Accept: 'application/json', ...options.headers };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  const token = anonymous ? null : tokenStore.get();
  if (token) headers.Authorization = `Bearer ${token}`;

  const timeout = AbortSignal.timeout(TIMEOUT_MS);
  let response: Response;
  let text: string;
  try {
    response = await fetch(`${BASE_URL}${path}`, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
      signal: signal ? AbortSignal.any([signal, timeout]) : timeout,
    });
    text = await response.text();
  } catch (error) {
    if (signal?.aborted) throw error;
    throw new ApiError(0, 'NETWORK_ERROR', fallbackMessage(0));
  }

  let data: any;
  try {
    data = text ? JSON.parse(text) : undefined;
  } catch {
    // JSON olmayan gövde (ör. proxy hata sayfası)
    if (response.ok) throw new ApiError(response.status, 'INVALID_RESPONSE', fallbackMessage(-1));
  }

  if (!response.ok) {
    if (response.status === 401 && !anonymous) onUnauthorized();
    throw new ApiError(
      response.status,
      data?.code ?? `HTTP_${response.status}`,
      data?.message || fallbackMessage(response.status),
      data?.correlationId,
    );
  }
  return data as T;
}
