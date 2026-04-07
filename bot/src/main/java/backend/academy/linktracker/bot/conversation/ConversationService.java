package backend.academy.linktracker.bot.conversation;

import backend.academy.linktracker.bot.util.Lists;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class ConversationService {

    private final Map<Long, Session> sessions = new ConcurrentHashMap<>();

    public Session get(long chatId) {
        return sessions.get(chatId);
    }

    public void clear(long chatId) {
        sessions.remove(chatId);
    }

    public void startTrack(long chatId) {
        sessions.put(chatId, Session.track());
    }

    public void startUntrack(long chatId) {
        sessions.put(chatId, Session.untrack());
    }

    public void put(long chatId, Session session) {
        sessions.put(chatId, session);
    }

    public sealed interface Session permits TrackSession, UntrackSession {
        static TrackSession track() {
            return new TrackSession(TrackStep.WAITING_LINK, null, List.of(), List.of());
        }

        static UntrackSession untrack() {
            return new UntrackSession(null);
        }
    }

    public enum TrackStep {
        WAITING_LINK,
        WAITING_TAGS,
        WAITING_FILTERS
    }

    public record TrackSession(TrackStep step, URI link, List<String> tags, List<String> filters) implements Session {
        public TrackSession {
            tags = Lists.copyOrEmpty(tags);
            filters = Lists.copyOrEmpty(filters);
        }
    }

    public record UntrackSession(URI link) implements Session {}
}
