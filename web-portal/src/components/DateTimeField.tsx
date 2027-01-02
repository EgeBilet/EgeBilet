'use client';

import { AntdRegistry } from '@ant-design/nextjs-registry';
import { ConfigProvider, DatePicker } from 'antd';
import trTR from 'antd/locale/tr_TR';
import dayjs, { type Dayjs } from 'dayjs';
import 'dayjs/locale/tr';
import { useId } from 'react';

// Ant Design renk türetmek için gerçek değer ister; variables.css ile aynı tutulmalı.
const theme = {
  token: {
    colorPrimary: '#14213d',
    colorText: '#14213d',
    colorBorder: '#dde0d8',
    colorError: '#c0362c',
    borderRadius: 10,
    controlHeight: 40,
    controlHeightLG: 48,
    fontFamily: "'Inter', system-ui, sans-serif",
  },
};

type Props = {
  label: string;
  name: string;
  value: Dayjs | null;
  onChange: (value: Dayjs | null) => void;
  error?: string;
};

/** Field'ın tarih ve saat seçicili hali. */
export function DateTimeField({ label, name, value, onChange, error }: Props) {
  const id = useId();
  const errorId = `${id}-error`;
  return (
    <div className="field">
      <label className="field__label" htmlFor={id}>{label}</label>
      <AntdRegistry>
        <ConfigProvider locale={trTR} theme={theme}>
          <DatePicker
            id={id}
            name={name}
            value={value}
            onChange={onChange}
            size="large"
            style={{ width: '100%' }}
            format="DD.MM.YYYY HH:mm"
            placeholder="GG.AA.YYYY SS:DD"
            showTime={{ format: 'HH:mm', minuteStep: 5 }}
            showNow={false}
            needConfirm={false}
            disabledDate={(date) => date.isBefore(dayjs(), 'day')}
            status={error ? 'error' : undefined}
            aria-invalid={!!error}
            aria-describedby={error ? errorId : undefined}
            classNames={{ popup: { root: 'date-time-popup' } }}
          />
        </ConfigProvider>
      </AntdRegistry>
      {error && <span id={errorId} className="field__error">{error}</span>}
    </div>
  );
}
