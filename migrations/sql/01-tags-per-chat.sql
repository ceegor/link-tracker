create table if not exists tags_new (
    id bigserial primary key,
    chat_id bigint not null references chats(id) on delete cascade,
    name text not null,
    constraint uq_tags_chat_name unique (chat_id, name)
);

create index if not exists idx_tags_new_chat_id on tags_new(chat_id);

insert into tags_new (chat_id, name)
select distinct s.chat_id, t.name
from subscription_tags st
    join subscriptions s on s.id = st.subscription_id
    join tags t on t.id = st.tag_id;

create table if not exists subscription_tags_new (
    subscription_id bigint not null references subscriptions(id) on delete cascade,
    tag_id bigint not null references tags_new(id) on delete cascade,
    primary key (subscription_id, tag_id)
);

create index if not exists idx_subscription_tags_new_subscription_id
    on subscription_tags_new(subscription_id);

create index if not exists idx_subscription_tags_new_tag_id
    on subscription_tags_new(tag_id);

insert into subscription_tags_new (subscription_id, tag_id)
select st.subscription_id, tn.id
from subscription_tags st
         join subscriptions s on s.id = st.subscription_id
         join tags t on t.id = st.tag_id
         join tags_new tn
              on tn.chat_id = s.chat_id
                  and tn.name = t.name;

drop table subscription_tags;
drop table tags;

alter table tags_new rename to tags;
alter table subscription_tags_new rename to subscription_tags;

alter index if exists idx_tags_new_chat_id rename to idx_tags_chat_id;
alter index if exists idx_subscription_tags_new_subscription_id rename to idx_subscription_tags_subscription_id;
alter index if exists idx_subscription_tags_new_tag_id rename to idx_subscription_tags_tag_id;
