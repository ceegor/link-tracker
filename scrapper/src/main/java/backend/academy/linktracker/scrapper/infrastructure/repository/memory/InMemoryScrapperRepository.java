// package backend.academy.linktracker.scrapper.infrastructure.repository.memory;
//
// import backend.academy.linktracker.scrapper.domain.exception.ChatAlreadyExistsException;
// import backend.academy.linktracker.scrapper.domain.exception.ChatNotFoundException;
// import backend.academy.linktracker.scrapper.domain.exception.LinkAlreadyTrackedException;
// import backend.academy.linktracker.scrapper.domain.exception.LinkNotFoundException;
// import backend.academy.linktracker.scrapper.domain.model.MonitoredLink;
// import backend.academy.linktracker.scrapper.domain.model.TrackedLink;
// import backend.academy.linktracker.scrapper.domain.repository.ScrapperRepository;
// import backend.academy.linktracker.scrapper.util.Lists;
// import backend.academy.linktracker.scrapper.util.UriNormalizer;
// import java.net.URI;
// import java.time.Instant;
// import java.util.ArrayList;
// import java.util.Collection;
// import java.util.List;
// import java.util.Map;
// import java.util.Set;
// import java.util.concurrent.ConcurrentHashMap;
// import java.util.concurrent.atomic.AtomicLong;
// import java.util.concurrent.locks.Lock;
// import java.util.concurrent.locks.ReentrantReadWriteLock;
//
// public class InMemoryScrapperRepository implements ScrapperRepository {
//
//    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
//    private final Lock readLock = lock.readLock();
//    private final Lock writeLock = lock.writeLock();
//
//    private final Set<Long> chats = ConcurrentHashMap.newKeySet();
//    /**
//     * Настройки ссылки для конкретного чата:
//     * chatId -> (url -> LinkRecord(globalLinkId, tags, filters))
//     */
//    private final Map<Long, Map<URI, LinkRecord>> linksByChat = new ConcurrentHashMap<>();
//
//    private final AtomicLong globalLinkIdSeq = new AtomicLong(0);
//    /**
//     * Глобальный индекс ссылок:
//     * url -> GlobalLink(id, watchers, lastUpdated)
//     */
//    private final Map<URI, GlobalLink> globalLinks = new ConcurrentHashMap<>();
//
//    @Override
//    public void registerChat(long chatId) {
//        writeLock.lock();
//        try {
//            if (!chats.add(chatId)) {
//                throw new ChatAlreadyExistsException(chatId);
//            }
//            linksByChat.putIfAbsent(chatId, new ConcurrentHashMap<>());
//        } finally {
//            writeLock.unlock();
//        }
//    }
//
//    @Override
//    public void deleteChat(long chatId) {
//        writeLock.lock();
//        try {
//            if (!chats.remove(chatId)) {
//                throw new ChatNotFoundException(chatId);
//            }
//            // берём все ссылки этого чата
//            Map<URI, LinkRecord> removed = linksByChat.remove(chatId);
//            if (removed == null || removed.isEmpty()) {
//                return;
//            }
//
//            // убираем chatId из watchers у каждой глобальной ссылки
//            for (URI url : removed.keySet()) {
//                GlobalLink gl = globalLinks.get(url);
//                if (gl == null) {
//                    continue;
//                }
//                gl.watchers.remove(chatId);
//                if (gl.watchers.isEmpty()) {
//                    globalLinks.remove(url);
//                }
//            }
//        } finally {
//            writeLock.unlock();
//        }
//    }
//
//    @Override
//    public List<TrackedLink> getLinks(long chatId) {
//        readLock.lock();
//        try {
//            Map<URI, LinkRecord> map = linksByChat.get(chatId);
//            if (map == null) {
//                throw new ChatNotFoundException(chatId);
//            }
//            return map.values().stream()
//                    .map(r -> new TrackedLink(r.globalLinkId(), r.url(), r.tags(), r.filters()))
//                    .toList();
//        } finally {
//            readLock.unlock();
//        }
//    }
//
//    @Override
//    public TrackedLink addLink(long chatId, URI link, List<String> tags, List<String> filters) {
//        writeLock.lock();
//        try {
//            Map<URI, LinkRecord> map = linksByChat.get(chatId);
//            if (map == null) {
//                throw new ChatNotFoundException(chatId);
//            }
//            URI normalized = UriNormalizer.normalize(link);
//
//            // получаем/создаём GlobalLink для URI (один id на URI)
//            GlobalLink gl = globalLinks.computeIfAbsent(
//                    normalized, uri -> new GlobalLink(globalLinkIdSeq.incrementAndGet(), uri));
//
//            // если ссылка уже есть у этого чата -> 409
//            LinkRecord record = new LinkRecord(gl.id, normalized, safeList(tags), safeList(filters));
//            LinkRecord existing = map.putIfAbsent(normalized, record);
//            if (existing != null) {
//                throw new LinkAlreadyTrackedException(chatId, normalized);
//            }
//
//            // добавляем чат в watchers
//            gl.watchers.add(chatId);
//
//            return new TrackedLink(record.globalLinkId(), record.url(), record.tags(), record.filters());
//        } finally {
//            writeLock.unlock();
//        }
//    }
//
//    @Override
//    public TrackedLink removeLink(long chatId, URI link) {
//        writeLock.lock();
//        try {
//            Map<URI, LinkRecord> map = linksByChat.get(chatId);
//            if (map == null) {
//                throw new ChatNotFoundException(chatId);
//            }
//            URI normalized = UriNormalizer.normalize(link);
//
//            // удаляем из чата
//            LinkRecord removed = map.remove(normalized);
//            if (removed == null) {
//                throw new LinkNotFoundException(chatId, normalized);
//            }
//
//            GlobalLink gl = globalLinks.get(normalized);
//            if (gl != null) {
//                gl.watchers.remove(chatId);
//
//                if (gl.watchers.isEmpty()) {
//                    globalLinks.remove(normalized);
//                }
//            }
//
//            return new TrackedLink(removed.globalLinkId(), removed.url(), removed.tags(), removed.filters());
//        } finally {
//            writeLock.unlock();
//        }
//    }
//
//    @Override
//    public Collection<MonitoredLink> findAllMonitoredLinks() {
//        readLock.lock();
//        try {
//            return globalLinks.values().stream()
//                    .map(link -> new MonitoredLink(
//                            link.id(), link.url(), new ArrayList<>(link.watchers()), link.lastUpdated()))
//                    .toList();
//        } finally {
//            readLock.unlock();
//        }
//    }
//
//    @Override
//    public void updateLastUpdated(long linkId, Instant lastUpdated) {
//        writeLock.lock();
//        try {
//            for (GlobalLink link : globalLinks.values()) {
//                if (link.id == linkId) {
//                    link.lastUpdated = lastUpdated;
//                    return;
//                }
//            }
//            throw new IllegalArgumentException("Link not found: " + linkId);
//        } finally {
//            writeLock.unlock();
//        }
//    }
//
//    @Override
//    public void clear() {
//        writeLock.lock();
//        try {
//            chats.clear();
//            linksByChat.clear();
//            globalLinks.clear();
//            globalLinkIdSeq.set(0);
//        } finally {
//            writeLock.unlock();
//        }
//    }
//
//    private static List<String> safeList(List<String> list) {
//        if (list == null) return List.of();
//        return list.stream().filter(s -> s != null && !s.isBlank()).toList();
//    }
//
//    public record LinkRecord(Long globalLinkId, URI url, List<String> tags, List<String> filters) {
//        public LinkRecord {
//            tags = Lists.copyOrEmpty(tags);
//            filters = Lists.copyOrEmpty(filters);
//        }
//    }
//
//    public static final class GlobalLink {
//        private final long id;
//        private final URI url;
//        private final Set<Long> watchers = ConcurrentHashMap.newKeySet();
//        private volatile Instant lastUpdated;
//
//        public GlobalLink(long id, URI url) {
//            this.id = id;
//            this.url = url;
//        }
//
//        public long id() {
//            return id;
//        }
//
//        public URI url() {
//            return url;
//        }
//
//        public Set<Long> watchers() {
//            return Set.copyOf(watchers);
//        }
//
//        public Instant lastUpdated() {
//            return lastUpdated;
//        }
//
//        public void lastUpdated(Instant v) {
//            this.lastUpdated = v;
//        }
//    }
// }
