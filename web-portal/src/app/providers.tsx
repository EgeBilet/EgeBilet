'use client';

import { useEffect, useState, type ReactNode } from 'react';
import { AuthProvider } from '../auth/AuthContext';

const USE_MOCKS = process.env.NEXT_PUBLIC_USE_MOCKS === 'true';

let mocks: Promise<unknown> | undefined;
function startMocks() {
  // msw/browser yalnızca tarayıcıda çözülür; bu koşul onu sunucu paketinden çıkarır.
  if (typeof window !== 'undefined') {
    mocks ??= import('../mocks/browser').then(({ worker }) => worker.start({ onUnhandledFrame: 'bypass' }));
  }
  return Promise.resolve(mocks);
}

export function Providers({ children }: { children: ReactNode }) {
  const [ready, setReady] = useState(!USE_MOCKS);

  useEffect(() => {
    if (USE_MOCKS) void startMocks().then(() => setReady(true));
  }, []);

  // Mock hazır olmadan sayfalar istek atmasın.
  return ready ? <AuthProvider>{children}</AuthProvider> : null;
}
