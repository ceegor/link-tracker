package backend.academy.linktracker.bot.command.impl;

import backend.academy.linktracker.bot.command.BotCommand;
import backend.academy.linktracker.bot.command.CommandContext;
import backend.academy.linktracker.bot.scrapper.ScrapperClient;
import backend.academy.linktracker.bot.scrapper.dto.LinkResponse;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class ListCommand implements BotCommand {

    private final ScrapperClient scrapper;

    public ListCommand(ScrapperClient scrapper) {
        this.scrapper = scrapper;
    }

    @Override
    public String name() {
        return "list";
    }

    @Override
    public String description() {
        return "Показать список отслеживаемых ссылок";
    }

    @Override
    public String handle(CommandContext context) {
        var resp = scrapper.getLinks(context.chatId());
        var links = resp.links() == null ? List.<LinkResponse>of() : resp.links();

        if (links.isEmpty()) {
            return "Список ссылок пуст.";
        }

        String tag = context.args() == null ? "" : context.args().trim();

        var filtered = tag.isBlank()
                ? links
                : links.stream()
                        .filter(l -> l.tags() != null && l.tags().contains(tag))
                        .toList();
        if (filtered.isEmpty()) {
            return "Список ссылок пуст.";
        }

        return filtered.stream().map(l -> l.url().toString()).collect(Collectors.joining("\n"));
    }
}
