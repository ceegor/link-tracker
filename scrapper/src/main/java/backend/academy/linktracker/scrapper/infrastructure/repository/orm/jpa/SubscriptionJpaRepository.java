package backend.academy.linktracker.scrapper.infrastructure.repository.orm.jpa;

import backend.academy.linktracker.scrapper.infrastructure.repository.orm.entity.SubscriptionEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SubscriptionJpaRepository extends JpaRepository<SubscriptionEntity, Long> {

    @Query("""
        select distinct s
        from SubscriptionEntity s
        left join fetch s.tags
        left join fetch s.filters
        join fetch s.link
        where s.chat.id = :chatId
        """)
    List<SubscriptionEntity> findAllDetailedByChatId(long chatId);

    @Query("""
        select distinct s
        from SubscriptionEntity s
        left join fetch s.tags
        left join fetch s.filters
        join fetch s.link
        where s.chat.id = :chatId
        and s.link.url = :url
        """)
    Optional<SubscriptionEntity> findDetailedByChatIdAndLinkUrl(long chatId, String url);

    @Query("""
    select distinct s
    from SubscriptionEntity s
    join fetch s.link
    left join fetch s.tags
    left join fetch s.filters
    where s.chat.id = :chatId
      and s.link.id = :linkId
    """)
    Optional<SubscriptionEntity> findDetailedByChatIdAndLinkId(long chatId, long linkId);

    boolean existsByChatIdAndLinkId(long chatId, long linkId);

    Optional<SubscriptionEntity> findByChatIdAndLinkId(long chatId, long linkId);

    long countByLinkId(long linkId);

    @Query("""
        select distinct s
        from SubscriptionEntity s
        join fetch s.chat
        join fetch s.link
        where s.link.id in :linkIds
        """)
    List<SubscriptionEntity> findAllByLinkIdInWithChatAndLink(Collection<Long> linkIds);

    @Query("""
        select distinct s
        from SubscriptionEntity s
        join fetch s.chat
        join fetch s.link
        """)
    List<SubscriptionEntity> findAllWithChatAndLink();

    @Query("""
        select distinct s
        from SubscriptionEntity s
        left join fetch s.tags
        left join fetch s.filters
        join fetch s.link
        """)
    List<SubscriptionEntity> findAllDetailed();

    @Query("""
        select distinct s
        from SubscriptionEntity s
        join fetch s.link
        left join fetch s.tags
        left join fetch s.filters
        where s.link.id in :linkIds
    """)
    List<SubscriptionEntity> findAllDetailedByLinkIdIn(List<Long> linkIds);

    @Query("""
    select count(distinct s.link.id)
    from SubscriptionEntity s
    where lower(s.link.url) like lower(concat('%', :host, '%'))
    """)
    long countDistinctLinksByHost(String host);
}
