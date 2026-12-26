import type { ButtonHTMLAttributes } from 'react';

type Props = ButtonHTMLAttributes<HTMLButtonElement> & {
  variant?: 'primary' | 'secondary';
  block?: boolean;
  /** İstek sürerken butonu kapatır (çift tıklamayı önler). */
  busy?: boolean;
};

export function Button({ variant = 'primary', block, busy, disabled, className = '', type = 'button', ...rest }: Props) {
  return (
    <button
      type={type}
      className={`button button--${variant}${block ? ' button--block' : ''} ${className}`.trim()}
      disabled={disabled || busy}
      aria-busy={busy || undefined}
      {...rest}
    />
  );
}
