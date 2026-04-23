--liquibase formatted sql

--changeset linktracker:00-initial-schema
create table if not exists chats (
    id bigint primary key,
    created_at timestamptz not null default now()
);

create table if not exists links (
    id bigserial primary key,
    url text not null unique,
    last_updated_at timestamptz null,
    created_at timestamptz not null default now()
);

create table if not exists subscriptions (
    id bigserial primary key,
    chat_id bigint not null references chats(id) on delete cascade,
    link_id bigint not null references links(id) on delete cascade,
    created_at timestamptz not null default now(),
    constraint uq_subscriptions_chat_link unique (chat_id, link_id)
);

create table if not exists tags (
    id bigserial primary key,
    chat_id bigint not null references chats(id) on delete cascade,
    name text not null,
    constraint uq_tags_chat_name unique (chat_id, name)
);

create table if not exists subscription_tags (
    subscription_id bigint not null references subscriptions(id) on delete cascade,
    tag_id bigint not null references tags(id) on delete cascade,
    primary key (subscription_id, tag_id)
);

create table if not exists filters (
    id bigserial primary key,
    name text not null unique
);

create table if not exists subscription_filters (
    subscription_id bigint not null references subscriptions(id) on delete cascade,
    filter_id bigint not null references filters(id) on delete cascade,
    primary key (subscription_id, filter_id)
);

create index if not exists idx_subscriptions_chat_id on subscriptions(chat_id);

create index if not exists idx_subscriptions_link_id on subscriptions(link_id);

create index if not exists idx_tags_chat_id on tags(chat_id);

create index if not exists idx_subscription_tags_subscription_id on subscription_tags(subscription_id);

create index if not exists idx_subscription_tags_tag_id on subscription_tags(tag_id);

create index if not exists idx_subscription_filters_subscription_id on subscription_filters(subscription_id);

create index if not exists idx_subscription_filters_filter_id on subscription_filters(filter_id);
