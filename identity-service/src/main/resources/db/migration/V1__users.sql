CREATE TABLE users (
    id            UUID PRIMARY KEY,
    email         VARCHAR(254) NOT NULL UNIQUE,
    password_hash VARCHAR(60)  NOT NULL,
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('USER', 'ORGANIZER')),
    created_at    TIMESTAMPTZ  NOT NULL
);
