-- order_id benzersizdir: bir sipariş için tek e-posta gönderilir.
CREATE TABLE notifications (
    id          uuid         PRIMARY KEY,
    order_id    uuid         NOT NULL UNIQUE,
    message_id  uuid         NOT NULL UNIQUE,
    email       varchar(320) NOT NULL,
    status      varchar(20)  NOT NULL CHECK (status IN ('PENDING', 'SENT', 'FAILED')),
    created_at  timestamptz  NOT NULL
);
