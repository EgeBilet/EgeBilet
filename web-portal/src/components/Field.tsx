import { useId, type InputHTMLAttributes, type ReactNode } from 'react';

type Props = InputHTMLAttributes<HTMLInputElement> & {
  label: string;
  error?: string;
  /** Girdinin sağına yerleşen düğme. */
  trailing?: ReactNode;
};

export function Field({ label, error, trailing, ...rest }: Props) {
  const id = useId();
  const errorId = `${id}-error`;
  return (
    <div className="field">
      <label className="field__label" htmlFor={id}>{label}</label>
      <div className="field__control">
        <input id={id} className="field__input" aria-invalid={!!error} aria-describedby={error ? errorId : undefined} {...rest} />
        {trailing}
      </div>
      {error && <span id={errorId} className="field__error">{error}</span>}
    </div>
  );
}
