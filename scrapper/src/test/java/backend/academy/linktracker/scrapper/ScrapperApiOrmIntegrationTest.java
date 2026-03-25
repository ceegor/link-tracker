package backend.academy.linktracker.scrapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
            "app.scheduler.enabled=false",
            "app.access-type=ORM",
            "spring.jpa.hibernate.ddl-auto=none",
            "spring.liquibase.change-log=file:../migrations/master.xml"
        })
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
public class ScrapperApiOrmIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void resetState() {
        jdbcTemplate.execute("""
            truncate table subscription_filters,
                           subscription_tags,
                           subscriptions,
                           filters,
                           tags,
                           links,
                           chats
            restart identity cascade
            """);
    }

    @Test
    void registerChat_returns200() throws Exception {
        mockMvc.perform(post("/tg-chat/1")).andExpect(status().isOk());
    }

    @Test
    void registerSameChatTwice_returns409() throws Exception {
        mockMvc.perform(post("/tg-chat/1")).andExpect(status().isOk());

        mockMvc.perform(post("/tg-chat/1")).andExpect(status().isConflict());
    }

    @Test
    void deleteUnknownChat_returns404() throws Exception {
        mockMvc.perform(delete("/tg-chat/1")).andExpect(status().isNotFound());
    }

    @Test
    void addAndGetLinks_returnsSavedLink() throws Exception {
        mockMvc.perform(post("/tg-chat/1")).andExpect(status().isOk());

        mockMvc.perform(post("/links")
                        .header("Tg-Chat-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "link", "https://github.com/user/repo",
                                "tags", List.of("work"),
                                "filters", List.of()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("https://github.com/user/repo"));

        mockMvc.perform(get("/links").header("Tg-Chat-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.links[0].url").value("https://github.com/user/repo"));
    }

    @Test
    void addDuplicateLink_returns409() throws Exception {
        mockMvc.perform(post("/tg-chat/1")).andExpect(status().isOk());

        mockMvc.perform(post("/links")
                        .header("Tg-Chat-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "link", "https://github.com/user/repo",
                                "tags", List.of("work"),
                                "filters", List.of()))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/links")
                        .header("Tg-Chat-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "link", "https://github.com/user/repo",
                                "tags", List.of("work"),
                                "filters", List.of()))))
                .andExpect(status().isConflict());
    }

    @Test
    void addLinkToUnknownChat_returns404() throws Exception {
        mockMvc.perform(post("/tg-chat/1")).andExpect(status().isOk());

        mockMvc.perform(post("/links")
                        .header("Tg-Chat-Id", "2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "link", "https://github.com/user/repo",
                                "tags", List.of(),
                                "filters", List.of()))))
                .andExpect(status().isNotFound());
    }

    @Test
    void removeLink_returns200() throws Exception {
        mockMvc.perform(post("/tg-chat/1")).andExpect(status().isOk());

        mockMvc.perform(post("/links")
                        .header("Tg-Chat-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "link", "https://github.com/user/repo",
                                "tags", List.of(),
                                "filters", List.of()))))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/links")
                        .header("Tg-Chat-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("link", "https://github.com/user/repo"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/links").header("Tg-Chat-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(0));
    }

    @Test
    void removeLinkFromUnknownChat_returns404() throws Exception {
        mockMvc.perform(post("/tg-chat/1")).andExpect(status().isOk());

        mockMvc.perform(post("/links")
                        .header("Tg-Chat-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "link", "https://github.com/user/repo",
                                "tags", List.of(),
                                "filters", List.of()))))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/links")
                        .header("Tg-Chat-Id", "999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("link", "https://github.com/user/repo"))))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/links").header("Tg-Chat-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.links[0].url").value("https://github.com/user/repo"));
    }

    @Test
    void workWithDeletedChat_returns404() throws Exception {
        mockMvc.perform(post("/tg-chat/1")).andExpect(status().isOk());

        mockMvc.perform(delete("/tg-chat/1")).andExpect(status().isOk());

        mockMvc.perform(post("/links")
                        .header("Tg-Chat-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "link", "https://github.com/user/repo",
                                "tags", List.of(),
                                "filters", List.of()))))
                .andExpect(status().isNotFound());
    }
}
