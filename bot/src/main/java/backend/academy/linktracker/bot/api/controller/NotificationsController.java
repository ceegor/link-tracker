package backend.academy.linktracker.bot.api.controller;

import backend.academy.linktracker.bot.api.BotNotificationHandler;
import backend.academy.linktracker.bot.api.dto.BotNotification;
import backend.academy.linktracker.bot.api.validation.BotNotificationValidator;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/notifications")
public class NotificationsController {

    private final BotNotificationHandler handler;
    private final BotNotificationValidator validator;

    public NotificationsController(BotNotificationHandler handler, BotNotificationValidator validator) {
        this.handler = handler;
        this.validator = validator;
    }

    @PostMapping
    public ResponseEntity<Void> postNotification(@Valid @RequestBody BotNotification notification) {
        validator.validate(notification);
        handler.handle(notification);
        return ResponseEntity.ok().build();
    }
}
