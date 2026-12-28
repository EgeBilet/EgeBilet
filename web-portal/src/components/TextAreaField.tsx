import { useId, type TextareaHTMLAttributes } from 'react';

type Props = TextareaHTMLAttributes<HTMLTextAreaElement> & { label: string; error?: string };

/** Field'ın çok satırlı hali. */
export function TextAreaField({ label, error, ...rest }: Props) {
  const id = useId();
  const errorId = `${id}-error`;
  return (
    <div className="field">
      <label className="field__label" htmlFor={id}>{label}</label>
      <textarea id={id} className="field__input" aria-invalid={!!error} aria-describedby={error ? errorId : undefined} {...rest} />
      {error && <span id={errorId} className="field__error">{error}</span>}
    </div>
  );
}
