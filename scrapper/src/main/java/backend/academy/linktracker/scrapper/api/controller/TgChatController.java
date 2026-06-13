package backend.academy.linktracker.scrapper.api.controller;

import backend.academy.linktracker.scrapper.domain.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import backend.academy.linktracker.scrapper.metrics.ScrapperMetrics;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/tg-chat")
public class TgChatController {

    private final ChatService chatService;
    private final ScrapperMetrics metrics;

    @PostMapping("/{id}")
    public ResponseEntity<Void> register(@PathVariable("id") long chatId) {
        metrics.incrementApiRequests("tg_chat_post");
        metrics.recordRequestDuration("database", "chats", () -> chatService.registerChat(chatId));
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") long chatId) {
        metrics.incrementApiRequests("tg_chat_delete");
        metrics.recordRequestDuration("database", "chats", () -> chatService.deleteChat(chatId));
        return ResponseEntity.ok().build();
    }
}
