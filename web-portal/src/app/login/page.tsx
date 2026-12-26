import { Suspense } from 'react';
import { LoginForm } from './LoginForm';

export default function LoginPage() {
  // useSearchParams, derleme sırasında Suspense sınırı ister.
  return (
    <Suspense>
      <LoginForm />
    </Suspense>
  );
}
