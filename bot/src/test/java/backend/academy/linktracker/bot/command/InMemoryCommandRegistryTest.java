package backend.academy.linktracker.bot.command;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

public class InMemoryCommandRegistryTest {

    @Test
    void constructor_throwsOnDuplicateNames_caseInsensitive() {
        var a = new StubCommand("start", "a");
        var b = new StubCommand("START", "b");

        assertThatThrownBy(() -> new InMemoryCommandRegistry(List.of(a, b)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Duplicate command name");
    }

    @Test
    void find_isCaseInsensitive() {
        var reg = new InMemoryCommandRegistry(List.of(new StubCommand("start", "x")));

        assertThat(reg.find("START")).isPresent();
        assertThat(reg.find("start")).isPresent();
    }

    @Test
    void allSorted_returnsCommandsSortedByName() {
        var reg = new InMemoryCommandRegistry(List.of(new StubCommand("help", "h"), new StubCommand("start", "s")));

        var sorted = reg.allSorted();
        assertThat(sorted).extracting(BotCommand::name).containsExactly("help", "start");
    }

    private static final class StubCommand implements BotCommand {
        private final String name;
        private final String desc;

        private StubCommand(String name, String desc) {
            this.name = name;
            this.desc = desc;
        }

        @Override
        public String name() {
            return name;
        }

        @Override
        public String description() {
            return desc;
        }

        @Override
        public String handle(CommandContext context) {
            return "ok";
        }
    }
}
