package backend.academy.linktracker.scrapper.configuration.resilience.backoff;

import backend.academy.linktracker.scrapper.properties.HttpResilienceProperties;
import backend.academy.linktracker.scrapper.properties.enums.BackoffStrategy;
import io.github.resilience4j.core.IntervalFunction;
import org.springframework.stereotype.Component;

@Component
public class ExponentialRetryBackoffStrategy implements RetryBackoffStrategy {

    @Override
    public boolean supports(BackoffStrategy strategy) {
        return strategy == BackoffStrategy.EXPONENTIAL;
    }

    @Override
    public IntervalFunction intervalFunction(HttpResilienceProperties.Retry props) {
        return IntervalFunction.ofExponentialBackoff(
                props.getWaitDuration(), props.getExponentialMultiplier(), props.getMaxWaitDuration());
    }
}
