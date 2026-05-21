--liquibase formatted sql

--changeset linktracker:01-notification-outbox
create table if not exists notification_outbox (
    id uuid primary key,
    notification_type text not null,
    text text not null,
    author text null,
    tg_chat_ids bigint[] not null,
    status text not null default 'NEW',
    attempts integer not null default 0,
    last_error text null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create index if not exists idx_notification_outbox_status_created_at on notification_outbox(status, created_at);
