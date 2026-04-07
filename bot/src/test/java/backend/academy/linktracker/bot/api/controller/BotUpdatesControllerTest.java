package backend.academy.linktracker.bot.api.controller;

import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import backend.academy.linktracker.bot.BotApplication;
import backend.academy.linktracker.bot.telegram.TelegramSender;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(
        classes = BotApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {"app.telegram.commands-menu-enabled=false", "app.telegram.polling-enabled=false"})
@AutoConfigureMockMvc
public class BotUpdatesControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private TelegramSender telegramSender;

    @Test
    void postUpdates_returns200_andSendsMessages() throws Exception {
        mockMvc.perform(post("/updates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "id",
                                1,
                                "url",
                                "https://github.com/user/repo",
                                "description",
                                "Update!",
                                "tgChatIds",
                                List.of(100, 200)))))
                .andExpect(status().isOk());

        verify(telegramSender).sendMessage(eq(100L), contains("Update!"));
        verify(telegramSender).sendMessage(eq(200L), contains("Update!"));
    }

    @Test
    void postInvalidUpdate_returns400() throws Exception {
        mockMvc.perform(post("/updates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("id", 1))))
                .andExpect(status().isBadRequest());
    }
}
