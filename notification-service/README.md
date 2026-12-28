# notification-service

Tamamlanan siparişin e-postasından sorumlu servis. Sorumlu: Eray Keskiner. REST ucu yoktur, başka servis çağırmaz; yalnızca Kafka'dan okur.

Gereken: Java 21 ve Docker.

```bash
docker compose up -d     # depo kökünde; PostgreSQL ve Kafka
cd notification-service
./mvnw spring-boot:run   # http://localhost:8086/actuator/health
./mvnw verify            # testler; PostgreSQL ve Kafka'yı Testcontainers açar
```

- **Port:** `8086`, yalnızca sağlık ucu.
- **Kafka:** `order.events` topic'inden `OrderCompleted` okur. Adres `SPRING_KAFKA_BOOTSTRAP_SERVERS` ile değişir. Servis kapalıyken gelen mesaj Kafka'da bekler, açılınca işlenir.
- **Veritabanı:** `notification_db`, kullanıcı `notification`. Farklı bir adres için `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` ve `SPRING_DATASOURCE_PASSWORD` kullanılır.
- **Gönderim kaydı:** `notifications` tablosu, sipariş başına tek satır. Durumlar: `PENDING`, `SENT`, `FAILED`.

Şimdilik yalnızca `PENDING` kaydı oluşur. QR'lı e-posta NTF-02'de, tekrar deneme ve dead-letter NTF-03'te eklenir; o zamana kadar işlenemeyen mesaj loga yazılıp atlanır.

## Order servisi olmadan deneme

Depo kökünde, `docker compose up -d` sonrası:

```bash
echo '{"messageId":"6f1c1a52-0000-4000-8000-000000000001","correlationId":"6f1c1a52-0000-4000-8000-000000000002","type":"OrderCompleted","version":1,"occurredAt":"2026-12-28T17:00:00Z","payload":{"orderId":"6f1c1a52-0000-4000-8000-000000000002","email":"ayse@example.com","eventTitle":"Kordon Caz Gecesi","ticketCodes":["EGE-1","EGE-2"]}}' | docker compose exec -T kafka /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 --topic order.events
docker compose exec postgres psql -U notification -d notification_db -c 'SELECT order_id, email, status FROM notifications'
```

Aynı mesaj yeniden gönderilirse ikinci kayıt oluşmaz. Yeni kayıt için `orderId` ve `messageId` değiştirilir.
