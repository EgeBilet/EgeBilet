-- E-posta gönderilene kadar boştur.
ALTER TABLE notifications ADD COLUMN sent_at timestamptz;
