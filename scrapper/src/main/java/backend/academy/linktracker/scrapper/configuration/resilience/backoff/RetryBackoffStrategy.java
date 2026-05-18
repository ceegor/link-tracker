package backend.academy.linktracker.scrapper.configuration.resilience.backoff;

import backend.academy.linktracker.scrapper.properties.HttpResilienceProperties;
import backend.academy.linktracker.scrapper.properties.enums.BackoffStrategy;
import io.github.resilience4j.core.IntervalFunction;

public interface RetryBackoffStrategy {

    boolean supports(BackoffStrategy strategy);

    IntervalFunction intervalFunction(HttpResilienceProperties.Retry properties);
}
