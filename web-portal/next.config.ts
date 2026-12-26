import type { NextConfig } from 'next';

const gateway = process.env.GATEWAY_URL || 'http://localhost:8080';

const config: NextConfig = {
  // next dev'in AGENTS.md üretmesini kapatır.
  agentRules: false,
  experimental: { agentUpgrade: false },
  // Depo kökünde başka bir lockfile olsa da proje kökü bu klasör.
  turbopack: { root: import.meta.dirname },
  // Mock kapalıyken /api istekleri gateway'e iletilir; tarayıcıda CORS gerekmez.
  async rewrites() {
    return [{ source: '/api/:path*', destination: `${gateway}/api/:path*` }];
  },
};

export default config;
