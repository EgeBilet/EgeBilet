import { toApiError, type ApiError } from './errors';

export interface PollOptions<T> {
  fetcher: (signal: AbortSignal) => Promise<T>;
  /** Sonraki sorguya kadar beklenecek süre (ms); null sorguyu bitirir. */
  interval: (data: T, elapsedMs: number) => number | null;
  onData: (data: T) => void;
  onError: (error: ApiError) => void;
  /** Varsayılan: ağ hatası ve 5xx tekrar denenir, 4xx sorguyu bitirir. */
  retryOnError?: (error: ApiError) => boolean;
  errorIntervalMs?: number;
}

/** İstekler üst üste binmez: yenisi, öncekinin yanıtından sonra planlanır. Durdurma fonksiyonu döner. */
export function poll<T>(options: PollOptions<T>): () => void {
  const { fetcher, interval, onData, onError, errorIntervalMs = 2000 } = options;
  const retryOnError = options.retryOnError ?? ((e: ApiError) => e.status === 0 || e.status >= 500);
  const controller = new AbortController();
  const startedAt = Date.now();
  let timer: ReturnType<typeof setTimeout> | undefined;

  async function tick() {
    let next: number | null;
    try {
      const data = await fetcher(controller.signal);
      if (controller.signal.aborted) return;
      onData(data);
      next = interval(data, Date.now() - startedAt);
    } catch (error) {
      if (controller.signal.aborted) return;
      const apiError = toApiError(error);
      onError(apiError);
      next = retryOnError(apiError) ? errorIntervalMs : null;
    }
    if (next !== null && !controller.signal.aborted) timer = setTimeout(tick, next);
  }

  void tick();
  return () => {
    controller.abort();
    clearTimeout(timer);
  };
}
