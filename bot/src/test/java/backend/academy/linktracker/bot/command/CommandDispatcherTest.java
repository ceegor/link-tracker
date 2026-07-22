package backend.academy.linktracker.bot.command;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.bot.metrics.BotMetrics;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

public class CommandDispatcherTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withBean(MeterRegistry.class, SimpleMeterRegistry::new)
            .withBean(BotMetrics.class)
            .withBean(CommandParser.class)
            .withBean(StartStubCommand.class)
            .withBean(HelpStubCommand.class)
            .withBean(InMemoryCommandRegistry.class)
            .withBean(CommandDispatcher.class);

    @Test
    void start_isDispatchedToStartCommand() {
        contextRunner.run(ctx -> {
            var dispatcher = ctx.getBean(CommandDispatcher.class);

            var reply = dispatcher.dispatch("/start", 1L, 2L).orElseThrow();
            assertThat(reply).contains("START_OK");
        });
    }

    @Test
    void help_isDispatchedToHelpCommand() {
        contextRunner.run(ctx -> {
            var dispatcher = ctx.getBean(CommandDispatcher.class);

            var reply = dispatcher.dispatch("/help", 1L, 2L).orElseThrow();
            assertThat(reply).isEqualTo("HELP_OK");
        });
    }

    @Test
    void unknownCommand_returnsFallbackMessage() {
        contextRunner.run(ctx -> {
            var dispatcher = ctx.getBean(CommandDispatcher.class);

            var reply = dispatcher.dispatch("/something", 1L, 2L).orElseThrow();
            assertThat(reply).isEqualTo(CommandDispatcher.UNKNOWN_COMMAND_MESSAGE);
        });
    }

    @Test
    void nonCommandText_returnsEmpty() {
        contextRunner.run(ctx -> {
            var dispatcher = ctx.getBean(CommandDispatcher.class);
            assertThat(dispatcher.dispatch("hello", 1L, 2L)).isEmpty();
        });
    }

    @Test
    void dispatcher_passesArgsToCommand() {
        new ApplicationContextRunner()
                .withBean(MeterRegistry.class, SimpleMeterRegistry::new)
                .withBean(BotMetrics.class)
                .withBean(CommandDispatcher.class)
                .withBean(CommandParser.class)
                .withBean(InMemoryCommandRegistry.class)
                .withBean(ArgEchoCommand.class)
                .run(ctx -> {
                    var dispatcher = ctx.getBean(CommandDispatcher.class);
                    var reply = dispatcher.dispatch("/echo 123", 10L, 20L).orElseThrow();
                    assertThat(reply).isEqualTo("args=123");
                });
    }

    static class HelpStubCommand implements BotCommand {
        @Override
        public String name() {
            return "help";
        }

        @Override
        public String description() {
            return "help";
        }

        @Override
        public String handle(CommandContext context) {
            return "HELP_OK";
        }
    }

    static class StartStubCommand implements BotCommand {
        @Override
        public String name() {
            return "start";
        }

        @Override
        public String description() {
            return "start";
        }

        @Override
        public String handle(CommandContext context) {
            return "START_OK";
        }
    }

    static class ArgEchoCommand implements BotCommand {
        @Override
        public String name() {
            return "echo";
        }

        @Override
        public String description() {
            return "echo";
        }

        @Override
        public String handle(CommandContext context) {
            return "args=" + context.args();
        }
    }
}
