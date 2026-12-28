import { defineConfig } from 'vitest/config';

export default defineConfig({
  test: {
    environment: 'jsdom',
    environmentOptions: { jsdom: { url: 'http://localhost/' } },
    env: { NEXT_PUBLIC_API_BASE_URL: 'http://localhost/api/v1' },
  },
});
