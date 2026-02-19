package backend.academy.linktracker.bot.telegram;

import backend.academy.linktracker.bot.properties.TelegramProperties;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

@Component
public class TelegramPollingLifecycle implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(TelegramPollingLifecycle.class);

    private final TelegramBot bot;
    private final TelegramProperties properties;
    private final TelegramUpdateProcessor processor;

    private final AtomicBoolean running = new AtomicBoolean(false);

    public TelegramPollingLifecycle(TelegramBot bot, TelegramUpdateProcessor processor, TelegramProperties properties) {
        this.bot = bot;
        this.processor = processor;
        this.properties = properties;
    }

    @Override
    public boolean isAutoStartup() {
        return properties.isPollingEnabled();
    }

    @Override
    public void start() {
        if (!running.compareAndSet(false, true)) {
            return;
        }

        bot.setUpdatesListener(updates -> {
            log.atDebug().addKeyValue("updatesCount", updates.size()).log("Received updates batch");

            for (var update : updates) {
                processor.process(update);
            }
            return UpdatesListener.CONFIRMED_UPDATES_ALL;
        });

        log.atInfo().log("Telegram polling started");
    }

    @Override
    public void stop() {
        if (!running.compareAndSet(true, false)) {
            return;
        }
        bot.removeGetUpdatesListener();
        log.atInfo().log("Telegram polling stopped");
    }

    @Override
    public boolean isRunning() {
        return running.get();
    }
}
