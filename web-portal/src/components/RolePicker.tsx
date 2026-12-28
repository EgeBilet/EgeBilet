import type { Role } from '../api/types';

const OPTIONS: { value: Role; label: string }[] = [
  { value: 'USER', label: 'Kullanıcı' },
  { value: 'ORGANIZER', label: 'Organizatör' },
];

export function RolePicker({ value, onChange }: { value: Role; onChange: (role: Role) => void }) {
  return (
    <fieldset className="roles">
      <legend className="field__label">Hesap türü</legend>
      {OPTIONS.map((option) => (
        <label key={option.value} className="roles__option">
          <input type="radio" name="role" value={option.value} checked={value === option.value} onChange={() => onChange(option.value)} />
          <span>{option.label}</span>
        </label>
      ))}
    </fieldset>
  );
}
