package backend.academy.linktracker.bot.api.controller;

import backend.academy.linktracker.bot.api.BotNotificationHandler;
import backend.academy.linktracker.bot.api.dto.BotNotification;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/notifications")
public class NotificationsController {

    private final BotNotificationHandler handler;

    public NotificationsController(BotNotificationHandler handler) {
        this.handler = handler;
    }

    @PostMapping
    public ResponseEntity<Void> postNotification(@Valid @RequestBody BotNotification notification) {
        handler.handle(notification);
        return ResponseEntity.ok().build();
    }
}
