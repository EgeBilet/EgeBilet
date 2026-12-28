# notification-service

Tamamlanan siparişin QR biletli e-postasını gönderen servis. Sorumlu: Eray Keskiner. REST ucu yoktur, başka servis çağırmaz; yalnızca Kafka'dan okur.

Gereken: Java 21 ve Docker.

```bash
docker compose up -d     # depo kökünde; PostgreSQL, Kafka ve Mailpit
cd notification-service
./mvnw spring-boot:run   # http://localhost:8086/actuator/health
./mvnw verify            # testler; PostgreSQL, Kafka ve Mailpit'i Testcontainers açar
```

- **Port:** `8086`, yalnızca sağlık ucu.
- **Kafka:** `order.events` topic'inden `OrderCompleted` okur. Adres `SPRING_KAFKA_BOOTSTRAP_SERVERS` ile değişir. Servis kapalıyken gelen mesaj Kafka'da bekler, açılınca işlenir.
- **Veritabanı:** `notification_db`, kullanıcı `notification`. Farklı bir adres için `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` ve `SPRING_DATASOURCE_PASSWORD` kullanılır.
- **E-posta:** SMTP adresi `SPRING_MAIL_HOST` ve `SPRING_MAIL_PORT` ile değişir; varsayılan yereldeki Mailpit (`localhost:1025`). Her bilet için ayrı QR vardır, içinde yalnızca `ticketCode` bulunur.
- **Gönderim kaydı:** `notifications` tablosu, sipariş başına tek satır. Durumlar: `PENDING`, `SENT`, `FAILED`.

E-posta gönderilince kayıt `SENT` olur, aynı sipariş için ikinci e-posta gitmez. Gönderim başarısızsa Kafka dinleyicisi mesajı hemen birkaç kez daha dener, sonra loga yazıp atlar; kayıt `PENDING` kalır. Beklemeli tekrar, `FAILED` durumu ve dead-letter NTF-03'te eklenir.

## Order servisi olmadan deneme

Depo kökünde, `docker compose up -d` sonrası:

```bash
echo '{"messageId":"6f1c1a52-0000-4000-8000-000000000001","correlationId":"6f1c1a52-0000-4000-8000-000000000002","type":"OrderCompleted","version":1,"occurredAt":"2026-12-28T17:00:00Z","payload":{"orderId":"6f1c1a52-0000-4000-8000-000000000002","email":"ayse@example.com","eventTitle":"Kordon Caz Gecesi","ticketCodes":["EGE-1","EGE-2"]}}' | docker compose exec -T kafka /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 --topic order.events
docker compose exec postgres psql -U notification -d notification_db -c 'SELECT order_id, email, status FROM notifications'
```

E-posta http://localhost:8025 adresinde görünür. Aynı mesaj yeniden gönderilirse ikinci e-posta gitmez; yeni e-posta için `orderId` ve `messageId` değiştirilir.
