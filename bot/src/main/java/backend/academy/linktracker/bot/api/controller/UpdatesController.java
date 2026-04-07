package backend.academy.linktracker.bot.api.controller;

import backend.academy.linktracker.bot.api.LinkUpdateNotifier;
import backend.academy.linktracker.bot.api.dto.LinkUpdate;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/updates")
public class UpdatesController {

    private final LinkUpdateNotifier notifier;

    public UpdatesController(LinkUpdateNotifier notifier) {
        this.notifier = notifier;
    }

    @PostMapping
    public ResponseEntity<Void> postUpdate(@Valid @RequestBody LinkUpdate update) {
        notifier.notify(update);
        return ResponseEntity.ok().build();
    }
}
