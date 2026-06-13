package backend.academy.linktracker.scrapper.domain.repository;

import backend.academy.linktracker.scrapper.domain.model.TrackedLink;
import org.springframework.data.jpa.repository.Query;
import java.net.URI;
import java.util.List;
import java.util.Optional;

public interface SubscriptionRepository {
    boolean existsByChatIdAndLinkId(long chatId, long linkId);

    long save(long chatId, long linkId);

    Optional<Long> findSubscriptionIdByChatIdAndLinkId(long chatId, long linkId);

    boolean deleteById(long subscriptionId);

    long countByLinkId(long linkId);

    List<TrackedLink> findTrackedLinksByChatId(long chatId);

    Optional<TrackedLink> findTrackedLinkByChatIdAndUrl(long chatId, URI url);

    Optional<TrackedLink> findTrackedLinkByChatIdAndLinkId(long chatId, long linkId);

    void replaceTagIds(long subscriptionId, List<Long> tagIds);

    void replaceFilterIds(long subscriptionId, List<Long> filterIds);
}
