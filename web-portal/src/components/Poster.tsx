// Etkinlik görseli yerine soyut afiş (docs/figma-plugin/code.js). Fotoğraf alanı sözleşmede yok.
const PALETTES = [
  ['#14213d', '#2e4a7d', '#c6f135'],
  ['#3b2f6b', '#14213d', '#ff9f7a'],
  ['#0f4c5c', '#14213d', '#c6f135'],
];

/** `seed` aynı kaldıkça (etkinlik id'si) afişin rengi de aynı kalır. */
export function Poster({ seed, className = '' }: { seed: string; className?: string }) {
  const [base, circle, accent] = PALETTES[[...seed].reduce((sum, c) => sum + c.charCodeAt(0), 0) % PALETTES.length];
  return (
    <svg className={`poster ${className}`.trim()} viewBox="0 0 400 160" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
      <rect width="400" height="160" fill={base} />
      <circle cx="312" cy="48" r="68" fill={circle} />
      <circle cx="312" cy="48" r="29" fill={accent} />
      <path d="M0 109C80 87 140 128 220 109S340 93 400 109V160H0Z" fill={accent} fillOpacity=".22" />
      <path d="M0 131C80 109 140 150 220 131S340 115 400 131V160H0Z" fill={accent} fillOpacity=".4" />
    </svg>
  );
}
