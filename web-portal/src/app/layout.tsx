import '@fontsource/inter/latin-400.css';
import '@fontsource/inter/latin-ext-400.css';
import '@fontsource/inter/latin-500.css';
import '@fontsource/inter/latin-ext-500.css';
import '@fontsource/inter/latin-700.css';
import '@fontsource/inter/latin-ext-700.css';
import '../styles/variables.css';
import '../styles/global.css';
import '../styles/components.css';
import type { Metadata, Viewport } from 'next';
import type { ReactNode } from 'react';
import { Footer } from '../components/Footer';
import { Header } from '../components/Header';
import { WaveBackground } from '../components/WaveBackground';
import { Providers } from './providers';

export const metadata: Metadata = { title: 'EgeBilet', icons: { icon: '/favicon.svg' } };
export const viewport: Viewport = { themeColor: '#14213d' };

export default function RootLayout({ children }: { children: ReactNode }) {
  return (
    <html lang="tr">
      <body>
        <Providers>
          <div className="layout">
            <Header />
            <main className="layout__main">
              <div className="layout__content">{children}</div>
              <WaveBackground />
            </main>
            <Footer />
          </div>
        </Providers>
      </body>
    </html>
  );
}
