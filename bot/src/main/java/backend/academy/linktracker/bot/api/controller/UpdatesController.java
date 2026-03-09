package backend.academy.linktracker.bot.api.controller;

import backend.academy.linktracker.bot.api.dto.LinkUpdate;
import backend.academy.linktracker.bot.telegram.TelegramSender;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/updates")
public class UpdatesController {

    private final TelegramSender sender;

    public UpdatesController(TelegramSender sender) {
        this.sender = sender;
    }

    @PostMapping
    public ResponseEntity<Void> postUpdate(@Valid @RequestBody LinkUpdate update) {
        String message = formatMessage(update);

        log.atInfo()
                .addKeyValue("updateId", update.id())
                .addKeyValue("url", update.url())
                .addKeyValue("tgChatIdsCount", update.tgChatIds().size())
                .log("Incoming link update");

        for (Long chatId : update.tgChatIds()) {
            try {
                sender.sendMessage(chatId, message);
            } catch (Exception e) {
                log.atError()
                        .addKeyValue("chatId", chatId)
                        .addKeyValue("updateId", update.id())
                        .setCause(e)
                        .log("Failed to notify chat about update");
            }
        }
        return ResponseEntity.ok().build();
    }

    private static String formatMessage(LinkUpdate update) {
        if (update.description() != null && !update.description().isBlank()) {
            return update.description();
        }
        return "Обнаружено обновление: " + update.url();
    }
}
