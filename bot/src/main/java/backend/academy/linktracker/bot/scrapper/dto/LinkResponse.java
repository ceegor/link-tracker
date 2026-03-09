package backend.academy.linktracker.bot.scrapper.dto;

import java.net.URI;
import java.util.List;

public record LinkResponse(
    Long id,
    URI url,
    List<String> tags,
    List<String> filters
) {
}
