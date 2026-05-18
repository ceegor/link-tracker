package backend.academy.linktracker.scrapper.configuration.resilience;

import java.util.function.Supplier;

public interface ExternalHttpExecutor {

    <T> T execute(String name, Supplier<T> supplier);

    static ExternalHttpExecutor noop() {
        return new ExternalHttpExecutor() {
            @Override
            public <T> T execute(String name, Supplier<T> supplier) {
                return supplier.get();
            }
        };
    }
}
