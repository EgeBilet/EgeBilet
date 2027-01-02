import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from '../api/errors';
import { EventForm } from '../app/(organizer)/organizer/events/new/EventForm';
import { validateEvent } from '../app/(organizer)/organizer/events/new/validation';
import { parseIstanbul } from '../format';

const createEvent = vi.hoisted(() => vi.fn());
vi.mock('../api/endpoints', () => ({ api: { createEvent } }));

const type = (label: string, value: string) => fireEvent.change(screen.getByLabelText(label), { target: { value } });
const pickDate = (value: string) => {
  const input = screen.getByLabelText('Tarih ve saat');
  fireEvent.mouseDown(input);
  fireEvent.change(input, { target: { value } });
  fireEvent.keyDown(input, { key: 'Enter', keyCode: 13 });
};
const submit = () => fireEvent.click(screen.getByRole('button', { name: 'Etkinliği oluştur' }));
const fill = () => {
  type('Etkinlik adı', '  Kordon Caz Gecesi ');
  pickDate('15.01.2099 20:00');
  type('Mekân', 'Kordon Sahnesi, İzmir');
  type('Açıklama', 'Açık hava caz konseri');
};

// Ant Design açılır paneli ResizeObserver ister; jsdom'da yok.
vi.stubGlobal('ResizeObserver', class { observe() {} unobserve() {} disconnect() {} });

beforeEach(() => vi.resetAllMocks());
afterEach(cleanup);

describe('etkinlik ekleme formu', () => {
  it('boş gönderimde hataları gösterir, istek atmaz', () => {
    render(<EventForm />);
    submit();
    expect(document.querySelectorAll('.field__error')).toHaveLength(4);
    expect(document.activeElement).toBe(screen.getByLabelText('Etkinlik adı'));
    expect(createEvent).not.toHaveBeenCalled();

    type('Mekân', 'Kordon');
    expect(screen.queryByText('Mekânı yaz.')).toBeNull();
  });

  it('tarihi UTC olarak gönderir ve sonucu gösterir', async () => {
    createEvent.mockResolvedValue({ id: 'e-9' });
    render(<EventForm />);
    fill();
    submit();
    expect(await screen.findByText(/“Kordon Caz Gecesi” oluşturuldu/)).toBeTruthy();
    expect(createEvent).toHaveBeenCalledExactlyOnceWith({
      title: 'Kordon Caz Gecesi',
      startsAt: '2099-01-15T17:00:00.000Z',
      venue: 'Kordon Sahnesi, İzmir',
      description: 'Açık hava caz konseri',
    });
  });

  it('sunucu hatasını gösterir, yazılanlar silinmez', async () => {
    createEvent.mockRejectedValue(new ApiError(403, 'FORBIDDEN', 'Bu işlem için yetkiniz yok.'));
    render(<EventForm />);
    fill();
    submit();
    expect((await screen.findByRole('alert')).textContent).toBe('Bu işlem için yetkiniz yok.');
    expect((screen.getByLabelText('Mekân') as HTMLInputElement).value).toBe('Kordon Sahnesi, İzmir');
    expect((screen.getByRole('button', { name: 'Etkinliği oluştur' }) as HTMLButtonElement).disabled).toBe(false);
  });

  it('geçmiş veya okunamayan tarihi kabul etmez', () => {
    const event = { title: 'a', startsAt: '2027-01-15T20:00', venue: 'b', description: 'c' };
    const start = parseIstanbul(event.startsAt).getTime();
    expect(validateEvent(event, start - 1)).toEqual({});
    expect(validateEvent(event, start)).toHaveProperty('startsAt');
    expect(validateEvent({ ...event, startsAt: '12027-01-15T20:00' })).toEqual({ startsAt: 'Geçerli bir tarih seç.' });
  });
});
