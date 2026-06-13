package backend.academy.linktracker.scrapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import backend.academy.linktracker.scrapper.configuration.ClientSideLinksCache;
import backend.academy.linktracker.scrapper.configuration.LinksCacheConfiguration;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
            "app.scheduler.enabled=false",
            "app.access-type=ORM",
            "spring.jpa.hibernate.ddl-auto=none",
            "spring.liquibase.change-log=file:../migrations/master.xml",
            "app.cache.links.ttl=1s"
        })
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
public class ScrapperApiOrmIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private CacheManager cacheManager;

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
        clearLinksCache();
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

    @Test
    void createAndGetTags_returnsSavedTags() throws Exception {
        mockMvc.perform(post("/tg-chat/1")).andExpect(status().isOk());

        mockMvc.perform(post("/tags")
                        .header("Tg-Chat-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "work"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("work"));

        mockMvc.perform(get("/tags").header("Tg-Chat-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.tags[0].name").value("work"));
    }

    @Test
    void createSameTagNameInDifferentChats_returns200() throws Exception {
        mockMvc.perform(post("/tg-chat/1")).andExpect(status().isOk());
        mockMvc.perform(post("/tg-chat/2")).andExpect(status().isOk());

        mockMvc.perform(post("/tags")
                        .header("Tg-Chat-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "work"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/tags")
                        .header("Tg-Chat-Id", "2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "work"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/tags").header("Tg-Chat-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.tags[0].name").value("work"));

        mockMvc.perform(get("/tags").header("Tg-Chat-Id", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.tags[0].name").value("work"));
    }

    @Test
    void renameTag_returnsUpdatedTag() throws Exception {
        mockMvc.perform(post("/tg-chat/1")).andExpect(status().isOk());

        mockMvc.perform(post("/tags")
                        .header("Tg-Chat-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "work"))))
                .andExpect(status().isOk());

        Long tagId = jdbcTemplate.queryForObject(
                "select id from tags where chat_id = ? and name = ?", Long.class, 1L, "work");

        mockMvc.perform(put("/tags/{tagId}", tagId)
                        .header("Tg-Chat-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "job"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(tagId))
                .andExpect(jsonPath("$.name").value("job"));
    }

    @Test
    void deleteTag_removesTag() throws Exception {
        mockMvc.perform(post("/tg-chat/1")).andExpect(status().isOk());

        mockMvc.perform(post("/tags")
                        .header("Tg-Chat-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "work"))))
                .andExpect(status().isOk());

        Long tagId = jdbcTemplate.queryForObject(
                "select id from tags where chat_id = ? and name = ?", Long.class, 1L, "work");

        mockMvc.perform(delete("/tags/{tagId}", tagId).header("Tg-Chat-Id", "1"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/tags").header("Tg-Chat-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(0));
    }

    @Test
    void replaceTags_updatesLinkTags() throws Exception {
        mockMvc.perform(post("/tg-chat/1")).andExpect(status().isOk());

        mockMvc.perform(post("/tags")
                        .header("Tg-Chat-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "work"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/tags")
                        .header("Tg-Chat-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "java"))))
                .andExpect(status().isOk());

        Long workTagId = jdbcTemplate.queryForObject(
                "select id from tags where chat_id = ? and name = ?", Long.class, 1L, "work");
        Long javaTagId = jdbcTemplate.queryForObject(
                "select id from tags where chat_id = ? and name = ?", Long.class, 1L, "java");

        mockMvc.perform(post("/links")
                        .header("Tg-Chat-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "link", "https://github.com/user/repo",
                                "tags", List.of("work"),
                                "filters", List.of()))))
                .andExpect(status().isOk());

        Long linkId = jdbcTemplate.queryForObject(
                "select id from links where url = ?", Long.class, "https://github.com/user/repo");

        mockMvc.perform(put("/links/{linkId}/tags", linkId)
                        .header("Tg-Chat-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("tagIds", List.of(javaTagId)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(linkId))
                .andExpect(jsonPath("$.tags[0]").value("java"));

        mockMvc.perform(get("/links").header("Tg-Chat-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.links[0].tags[0]").value("java"));
    }

    @Test
    void replaceTags_withForeignChatTag_returns400() throws Exception {
        mockMvc.perform(post("/tg-chat/1")).andExpect(status().isOk());
        mockMvc.perform(post("/tg-chat/2")).andExpect(status().isOk());

        mockMvc.perform(post("/links")
                        .header("Tg-Chat-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "link", "https://github.com/user/repo",
                                "tags", List.of(),
                                "filters", List.of()))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/tags")
                        .header("Tg-Chat-Id", "2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "foreign"))))
                .andExpect(status().isOk());

        Long foreignTagId = jdbcTemplate.queryForObject(
                "select id from tags where chat_id = ? and name = ?", Long.class, 2L, "foreign");

        Long linkId = jdbcTemplate.queryForObject(
                "select id from links where url = ?", Long.class, "https://github.com/user/repo");

        mockMvc.perform(put("/links/{linkId}/tags", linkId)
                        .header("Tg-Chat-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("tagIds", List.of(foreignTagId)))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void renameTag_toExistingNameInSameChat_returns409() throws Exception {
        mockMvc.perform(post("/tg-chat/1")).andExpect(status().isOk());

        mockMvc.perform(post("/tags")
                        .header("Tg-Chat-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "work"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/tags")
                        .header("Tg-Chat-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "java"))))
                .andExpect(status().isOk());

        Long workTagId = jdbcTemplate.queryForObject(
                "select id from tags where chat_id = ? and name = ?", Long.class, 1L, "work");

        mockMvc.perform(put("/tags/{tagId}", workTagId)
                        .header("Tg-Chat-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "java"))))
                .andExpect(status().isConflict());
    }

    @Test
    void deleteTag_doesNotDeleteSameNamedTagInAnotherChat() throws Exception {
        mockMvc.perform(post("/tg-chat/1")).andExpect(status().isOk());
        mockMvc.perform(post("/tg-chat/2")).andExpect(status().isOk());

        mockMvc.perform(post("/tags")
                        .header("Tg-Chat-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "work"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/tags")
                        .header("Tg-Chat-Id", "2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "work"))))
                .andExpect(status().isOk());

        Long tagIdChat1 = jdbcTemplate.queryForObject(
                "select id from tags where chat_id = ? and name = ?", Long.class, 1L, "work");

        mockMvc.perform(delete("/tags/{tagId}", tagIdChat1).header("Tg-Chat-Id", "1"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/tags").header("Tg-Chat-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(0));

        mockMvc.perform(get("/tags").header("Tg-Chat-Id", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.tags[0].name").value("work"));
    }

    @Test
    void getLinks_cachesResponseAndEvictsItAfterRemove() throws Exception {
        mockMvc.perform(post("/tg-chat/1")).andExpect(status().isOk());

        mockMvc.perform(post("/links")
                        .header("Tg-Chat-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "link", "https://github.com/spring-projects/spring-framework",
                                "tags", List.of("work"),
                                "filters", List.of()))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/links").header("Tg-Chat-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(1));

        String cacheValue = redisTemplate.opsForValue().get("links::1");
        assertThat(cacheValue)
                .contains("\"url\":\"https://github.com/spring-projects/spring-framework\"")
                .contains("\"size\":1");

        mockMvc.perform(delete("/links")
                        .header("Tg-Chat-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("link", "https://github.com/spring-projects/spring-framework"))))
                .andExpect(status().isOk());

        assertThat(redisTemplate.hasKey("links::1")).isFalse();
    }

    @Test
    void getLinks_evictsCachedResponseAfterTtl() throws Exception {
        mockMvc.perform(post("/tg-chat/1")).andExpect(status().isOk());

        mockMvc.perform(post("/links")
                        .header("Tg-Chat-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "link", "https://github.com/spring-projects/spring-framework",
                                "tags", List.of("work"),
                                "filters", List.of()))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/links").header("Tg-Chat-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(1));

        assertThat(redisTemplate.hasKey("links::1")).isTrue();

        await().atMost(Duration.ofSeconds(3))
                .pollInterval(Duration.ofMillis(100))
                .untilAsserted(
                        () -> assertThat(redisTemplate.hasKey("links::1")).isFalse());

        mockMvc.perform(get("/links").header("Tg-Chat-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(1));

        assertThat(redisTemplate.hasKey("links::1")).isTrue();
    }

    private void clearLinksCache() {
        Cache linksCache = cacheManager.getCache(LinksCacheConfiguration.LINKS_CACHE_NAME);
        if (linksCache instanceof ClientSideLinksCache clientSideLinksCache) {
            clientSideLinksCache.clearLocal();
        }
        redisTemplate.delete(List.of(
                LinksCacheConfiguration.LINKS_CACHE_NAME + "::1",
                LinksCacheConfiguration.LINKS_CACHE_NAME + "::2",
                LinksCacheConfiguration.LINKS_CACHE_NAME + "::999"));
    }
}
