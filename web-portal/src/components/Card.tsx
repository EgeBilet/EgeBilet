import type { HTMLAttributes } from 'react';

export function Card({ narrow, className = '', ...rest }: HTMLAttributes<HTMLDivElement> & { narrow?: boolean }) {
  return <div className={`card${narrow ? ' card--narrow' : ''} ${className}`.trim()} {...rest} />;
}
