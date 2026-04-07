package backend.academy.linktracker.bot.command.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.command.CommandContext;
import backend.academy.linktracker.bot.scrapper.ScrapperClient;
import backend.academy.linktracker.bot.scrapper.dto.LinkResponse;
import backend.academy.linktracker.bot.scrapper.dto.ListLinksResponse;
import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

public class ListCommandTest {

    private ScrapperClient scrapperClient;
    private ListCommand listCommand;

    @BeforeEach
    void setUp() {
        scrapperClient = Mockito.mock(ScrapperClient.class);
        listCommand = new ListCommand(scrapperClient);
    }

    @Test
    void returnsEmptyMessage_whenNoLinks() {
        when(scrapperClient.getLinks(1L)).thenReturn(new ListLinksResponse(List.of(), 0));

        String result = listCommand.handle(new CommandContext(1L, 10L, "/list", ""));
        assertThat(result).isEqualTo("Список ссылок пуст.");
    }

    @Test
    void returnsAllLinks_whenLinksExist() {
        when(scrapperClient.getLinks(1L))
                .thenReturn(new ListLinksResponse(
                        List.of(
                                new LinkResponse(
                                        1L, URI.create("https://github.com/user/repo1"), List.of("work"), List.of()),
                                new LinkResponse(
                                        2L, URI.create("https://github.com/user/repo2"), List.of("study"), List.of())),
                        2));

        String result = listCommand.handle(new CommandContext(1L, 10L, "/list work", "work"));
        assertThat(result).contains("https://github.com/user/repo1");
        assertThat(result).doesNotContain("https://github.com/user/repo2");
    }

    @Test
    void returnsEmptyMessage_whenTagSpecifiedButNothingFound() {
        when(scrapperClient.getLinks(1L))
                .thenReturn(new ListLinksResponse(
                        List.of(new LinkResponse(
                                1L, URI.create("https://github.com/user/repo1"), List.of("work"), List.of())),
                        1));

        String result = listCommand.handle(new CommandContext(1L, 10L, "/list study", "study"));
        assertThat(result).isEqualTo("Список ссылок пуст.");
    }
}
