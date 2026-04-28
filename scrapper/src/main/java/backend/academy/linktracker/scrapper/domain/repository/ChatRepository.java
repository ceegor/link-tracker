package backend.academy.linktracker.scrapper.domain.repository;

public interface ChatRepository {
    boolean existsById(long chatId);

    void save(long chatId);

    void deleteById(long chatId);
}
