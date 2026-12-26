'use client';

import { useEffect, useRef, useState } from 'react';
import type { ApiError } from './errors';
import { poll, type PollOptions } from './poll';

type Options<T> = Pick<PollOptions<T>, 'retryOnError' | 'errorIntervalMs'> & {
  /** Verilmezse istek bir kez yapılır. */
  interval?: PollOptions<T>['interval'];
  enabled?: boolean;
};

/**
 * `key` değişince sorgu baştan başlar; fetcher ve interval her turda güncel halleriyle okunur.
 * Örnek: usePolling(`order:${id}`, (s) => api.getOrder(id, s), { interval: (o) => o.status === 'PENDING' ? 2000 : null })
 */
export function usePolling<T>(key: string, fetcher: (signal: AbortSignal) => Promise<T>, options: Options<T> = {}) {
  const { enabled = true } = options;
  const [state, setState] = useState<{ key: string; data?: T; error?: ApiError }>({ key });
  const latest = useRef({ fetcher, options });
  latest.current = { fetcher, options };

  useEffect(() => {
    if (!enabled) return;
    setState({ key });
    return poll<T>({
      fetcher: (signal) => latest.current.fetcher(signal),
      interval: (data, elapsed) => latest.current.options.interval?.(data, elapsed) ?? null,
      retryOnError: latest.current.options.retryOnError ?? (latest.current.options.interval ? undefined : () => false),
      errorIntervalMs: latest.current.options.errorIntervalMs,
      onData: (data) => setState({ key, data }),
      onError: (error) => setState((previous) => ({ key, data: previous.data, error })),
    });
  }, [key, enabled]);

  // Anahtar değiştiği ilk render'da eski veriyi gösterme.
  const current = state.key === key ? state : { key, data: undefined, error: undefined };
  return { data: current.data, error: current.error, loading: enabled && current.data === undefined && !current.error };
}
