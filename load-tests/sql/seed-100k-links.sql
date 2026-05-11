truncate table subscription_filters,
               subscription_tags,
               subscriptions,
               filters,
               tags,
               links,
               chats
restart identity cascade;

insert into chats(id)
select chat_id
from generate_series(1, 1000) as users(chat_id);

insert into links(url, last_updated_at)
select 'https://github.com/spring-projects/spring-framework/issues/' || link_id,
       now()
from generate_series(1, 100000) as links(link_id);

insert into subscriptions(chat_id, link_id)
select chat_id,
       (chat_id - 1) * 100 + link_offset
from generate_series(1, 1000) as users(chat_id)
         cross join generate_series(1, 100) as offsets(link_offset);

