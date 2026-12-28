import { Suspense } from 'react';
import { GuestOnly } from '../../auth/GuestOnly';
import { RegisterForm } from './RegisterForm';

export default function RegisterPage() {
  // useSearchParams, derleme sırasında Suspense sınırı ister.
  return (
    <Suspense>
      <GuestOnly>
        <RegisterForm />
      </GuestOnly>
    </Suspense>
  );
}
