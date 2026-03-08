package backend.academy.linktracker.bot.telegram;

import backend.academy.linktracker.bot.properties.TelegramProperties;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.Update;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class TelegramUpdatesListener implements UpdatesListener {

    private final TelegramBot bot;
    private final TelegramUpdateProcessor processor;
    private final TelegramProperties properties;

    public TelegramUpdatesListener(TelegramBot bot, TelegramUpdateProcessor processor, TelegramProperties properties) {
        this.bot = bot;
        this.processor = processor;
        this.properties = properties;
    }

    @PostConstruct
    public void init() {
        if (!properties.isPollingEnabled()) {
            log.atDebug().log("Polling disabled");
            return;
        }

        bot.setUpdatesListener(this);
        log.atInfo().log("Telegram polling started");
    }

    @PreDestroy
    public void shutdown() {
        bot.removeGetUpdatesListener();
        log.atInfo().log("Telegram polling stopped");
    }

    @Override
    public int process(List<Update> updates) {
        log.atDebug().addKeyValue("updatesCount", updates.size()).log("Received updates batch");

        for (var update : updates) {
            try {
                processor.process(update);
            } catch (Exception e) {
                log.atError().setCause(e).log("Failed to process update");
            }
        }

        return CONFIRMED_UPDATES_ALL;
    }
}
