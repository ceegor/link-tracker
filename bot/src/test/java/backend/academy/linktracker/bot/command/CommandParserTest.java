package backend.academy.linktracker.bot.command;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

public class CommandParserTest {

    private final CommandParser parser = new CommandParser();

    @Test
    void parse_null_returnsEmpty() {
        assertThat(parser.parse(null)).isEmpty();
    }

    @Test
    void parse_blank_returnsEmpty() {
        assertThat(parser.parse("    ")).isEmpty();
    }

    @Test
    void parse_textWithoutSlash_returnsEmpty() {
        assertThat(parser.parse("hello")).isEmpty();
    }

    @Test
    void parse_commandOnly_parsesName() {
        var cmd = parser.parse("/start").orElseThrow();
        assertThat(cmd.name()).isEqualTo("start");
        assertThat(cmd.args()).isEmpty();
    }

    @Test
    void parse_commandWithSpaces_trimsCorrectly() {
        var cmd = parser.parse("    /help   ").orElseThrow();
        assertThat(cmd.name()).isEqualTo("help");
        assertThat(cmd.args()).isEmpty();
    }

    @Test
    void parse_commandWithMention_stripsBotName() {
        var cmd = parser.parse("/start@MyBot").orElseThrow();
        assertThat(cmd.name()).isEqualTo("start");
        assertThat(cmd.args()).isEmpty();
    }

    @Test
    void parse_commandWithArgs_returnsArgs() {
        var cmd = parser.parse("/track https://example.com").orElseThrow();
        assertThat(cmd.name()).isEqualTo("track");
        assertThat(cmd.args()).isEqualTo("https://example.com");
    }
}
