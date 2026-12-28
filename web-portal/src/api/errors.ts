export class ApiError extends Error {
  constructor(
    /** HTTP durumu; sunucuya ulaşılamadıysa 0. */
    readonly status: number,
    readonly code: string,
    message: string,
    readonly correlationId?: string,
  ) {
    super(message);
    this.name = 'ApiError';
  }
}

const FALLBACK: Record<number, string> = {
  0: 'Sunucuya ulaşılamadı. Bağlantınızı kontrol edip tekrar deneyin.',
  400: 'Girilen bilgileri kontrol edin.',
  401: 'Oturumunuz sona erdi. Lütfen tekrar giriş yapın.',
  403: 'Bu işlem için yetkiniz yok.',
  404: 'Aradığınız kayıt bulunamadı.',
  409: 'Bu kayıt zaten var.',
};

export function fallbackMessage(status: number) {
  return FALLBACK[status] ?? 'Beklenmeyen bir hata oluştu. Lütfen tekrar deneyin.';
}

export function toApiError(error: unknown): ApiError {
  return error instanceof ApiError ? error : new ApiError(-1, 'UNKNOWN', fallbackMessage(-1));
}
