import { toApiError } from '../api/errors';
import { Alert } from './Alert';

/** Ortak hata gövdesinin ({ code, message, correlationId }) tek gösterim yeri. */
export function ErrorAlert({ error }: { error: unknown }) {
  if (!error) return null;
  const { message, correlationId } = toApiError(error);
  return (
    <Alert tone="error">
      {message}
      {correlationId && <span className="alert__meta">Hata takip numarası: {correlationId}</span>}
    </Alert>
  );
}
