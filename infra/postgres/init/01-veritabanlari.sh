#!/bin/bash
# Servis başına ayrı veritabanı. Bilgi gizleme gereği servisler birbirinin
# veritabanına bağlanmaz. Bu betik yalnızca veri klasörü boşken çalışır;
# yeniden çalıştırmak için: docker compose down -v
set -euo pipefail

for db in identity_db event_db ticket_db order_db payment_db notification_db; do
  echo "Veritabanı oluşturuluyor: ${db}"
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres \
    -c "CREATE DATABASE ${db} OWNER ${POSTGRES_USER}"
done
