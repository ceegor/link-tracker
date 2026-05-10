--liquibase formatted sql

--changeset linktracker-bot:01-processed-kafka-events
create table if not exists processed_kafka_events (
    event_id uuid primary key,
    processed_at timestamptz not null default now()
);
