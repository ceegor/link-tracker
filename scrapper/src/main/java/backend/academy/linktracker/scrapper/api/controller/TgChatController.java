package backend.academy.linktracker.scrapper.api.controller;

import backend.academy.linktracker.scrapper.domain.service.ScrapperService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/tg-chat")
public class TgChatController {

    private final ScrapperService service;

    public TgChatController(ScrapperService service) {
        this.service = service;
    }

    @PostMapping("/{id}")
    public ResponseEntity<Void> register(@PathVariable("id") long chatId) {
        service.registerChat(chatId);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") long chatId) {
        service.deleteChat(chatId);
        return ResponseEntity.ok().build();
    }
}
