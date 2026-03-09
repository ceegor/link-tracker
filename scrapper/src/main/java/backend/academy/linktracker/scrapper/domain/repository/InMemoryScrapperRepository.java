package backend.academy.linktracker.scrapper.domain.repository;

import backend.academy.linktracker.scrapper.domain.exception.ChatAlreadyExistsException;
import backend.academy.linktracker.scrapper.domain.exception.ChatNotFoundException;
import backend.academy.linktracker.scrapper.domain.exception.LinkAlreadyTrackedException;
import backend.academy.linktracker.scrapper.domain.exception.LinkNotFoundException;
import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryScrapperRepository {

    private final Set<Long> chats = ConcurrentHashMap.newKeySet();
    /**
     * Настройки ссылки для конкретного чата:
     * chatId -> (url -> LinkRecord(tags, filters, globalId)
     */
    private final Map<Long, Map<URI, LinkRecord>> linksByChat = new ConcurrentHashMap<>();

    private final AtomicLong globalLinkIdSeq = new AtomicLong(0);
    /**
     * Глобальный индекс ссылок:
     * url -> GlobalLink(id, watchers, lastUpdated)
     */
    private final Map<URI, GlobalLink> globalLinks = new ConcurrentHashMap<>();

    public void registerChat(long chatId) {
        if (!chats.add(chatId)) {
            throw new ChatAlreadyExistsException(chatId);
        }
        linksByChat.putIfAbsent(chatId, new ConcurrentHashMap<>());
    }

    public void deleteChat(long chatId) {
        if (!chats.remove(chatId)) {
            throw new ChatNotFoundException(chatId);
        }
        // берём все ссылки этого чата
        Map<URI, LinkRecord> removed = linksByChat.remove(chatId);
        if (removed == null || removed.isEmpty()) {
            return;
        }

        // убираем chatId из watchers у каждой глобальной ссылки
        for (URI url : removed.keySet()) {
            GlobalLink gl = globalLinks.get(url);
            if (gl == null) {
                continue;
            }
            gl.watchers.remove(chatId);
            if (gl.watchers.isEmpty()) {
                globalLinks.remove(url);
            }
        }
    }

    public List<LinkRecord> getLinks(long chatId) {
        Map<URI, LinkRecord> map = linksByChat.get(chatId);
        if (map == null) {
            throw new ChatNotFoundException(chatId);
        }
        return new ArrayList<>(map.values());
    }

    public LinkRecord addLink(long chatId, URI link, List<String> tags, List<String> filters) {
        Map<URI, LinkRecord> map = linksByChat.get(chatId);
        if (map == null) {
            throw new ChatNotFoundException(chatId);
        }
        URI normalized = normalize(link);

        // получаем/создаём GlobalLink для URI (один id на URI)
        GlobalLink gl =
                globalLinks.computeIfAbsent(normalized, uri -> new GlobalLink(globalLinkIdSeq.incrementAndGet(), uri));

        // если ссылка уже есть у этого чата -> 409
        LinkRecord record = new LinkRecord(gl.id, normalized, safeList(tags), safeList(filters));
        LinkRecord existing = map.putIfAbsent(normalized, record);
        if (existing != null) {
            throw new LinkAlreadyTrackedException(chatId, normalized);
        }

        // добавляем чат в watchers
        gl.watchers.add(chatId);

        return record;
    }

    public LinkRecord removeLink(long chatId, URI link) {
        Map<URI, LinkRecord> map = linksByChat.get(chatId);
        if (map == null) {
            throw new ChatNotFoundException(chatId);
        }
        URI normalized = normalize(link);

        // удаляем из чата
        LinkRecord removed = map.remove(normalized);
        if (removed == null) {
            throw new LinkNotFoundException(chatId, normalized);
        }

        // убираем chatId из watchers
        GlobalLink gl = globalLinks.get(normalized);
        if (gl != null) {
            gl.watchers.remove(chatId);

            // если watchers пустой, то удаляем globalLink запись
            if (gl.watchers.isEmpty()) {
                globalLinks.remove(normalized);
            }
        }

        return removed;
    }

    public Collection<GlobalLink> allGlobalLinks() {
        return globalLinks.values();
    }

    public void clear() {
        chats.clear();
        linksByChat.clear();
        globalLinks.clear();
        globalLinkIdSeq.set(0);
    }

    private static URI normalize(URI uri) {
        return URI.create(uri.toString().trim());
    }

    private static List<String> safeList(List<String> list) {
        if (list == null) return List.of();
        return list.stream().filter(s -> s != null && !s.isBlank()).toList();
    }

    public record LinkRecord(Long chatId, URI url, List<String> tags, List<String> filters) {}

    public static final class GlobalLink {
        private final long id;
        private final URI url;
        private final Set<Long> watchers = ConcurrentHashMap.newKeySet();
        private volatile Instant lastUpdated;

        public GlobalLink(long id, URI url) {
            this.id = id;
            this.url = url;
        }

        public long id() {
            return id;
        }

        public URI url() {
            return url;
        }

        public Set<Long> watchers() {
            return watchers;
        }

        public Instant lastUpdated() {
            return lastUpdated;
        }

        public void lastUpdated(Instant v) {
            this.lastUpdated = v;
        }
    }
}
