#!/bin/bash
# Servis başına ayrı veritabanı ve kullanıcı. Bilgi gizleme gereği servisler
# birbirinin veritabanına bağlanamaz: CONNECT yetkisi yalnızca sahibindedir.
# Kullanıcı adı ve parola aynıdır (order / order); yalnızca yerel ortam içindir.
# Bu betik yalnızca veri klasörü boşken çalışır;
# yeniden çalıştırmak için: docker compose down -v
set -euo pipefail

for service in identity event ticket order payment notification; do
  db="${service}_db"
  echo "Veritabanı ve kullanıcı oluşturuluyor: ${db} / ${service}"
  # "order" SQL'de ayrılmış sözcük olduğu için adlar çift tırnakla yazılır.
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres \
    -c "CREATE USER \"${service}\" WITH PASSWORD '${service}'" \
    -c "CREATE DATABASE \"${db}\" OWNER \"${service}\"" \
    -c "REVOKE CONNECT ON DATABASE \"${db}\" FROM PUBLIC"
done
