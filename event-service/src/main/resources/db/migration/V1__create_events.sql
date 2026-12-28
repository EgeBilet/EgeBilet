CREATE TABLE events (
    id           uuid         PRIMARY KEY,
    organizer_id uuid         NOT NULL,
    title        varchar(255) NOT NULL,
    starts_at    timestamptz  NOT NULL,
    venue        varchar(255) NOT NULL,
    description  text         NOT NULL
);
