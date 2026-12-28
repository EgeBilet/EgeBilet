import { Suspense } from 'react';
import { GuestOnly } from '../../auth/GuestOnly';
import { LoginForm } from './LoginForm';

export default function LoginPage() {
  // useSearchParams, derleme sırasında Suspense sınırı ister.
  return (
    <Suspense>
      <GuestOnly>
        <LoginForm />
      </GuestOnly>
    </Suspense>
  );
}
