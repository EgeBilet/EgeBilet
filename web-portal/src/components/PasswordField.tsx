'use client';

import { useState, type ComponentProps } from 'react';
import { Field } from './Field';

/** Parolayı gösterip gizleyebilen form alanı. */
export function PasswordField(props: Omit<ComponentProps<typeof Field>, 'type' | 'trailing'>) {
  const [visible, setVisible] = useState(false);
  return (
    <Field
      {...props}
      type={visible ? 'text' : 'password'}
      trailing={
        <button type="button" className="field__toggle" aria-label={`${props.label}: ${visible ? 'Gizle' : 'Göster'}`} onClick={() => setVisible(!visible)}>
          {visible ? 'Gizle' : 'Göster'}
        </button>
      }
    />
  );
}
