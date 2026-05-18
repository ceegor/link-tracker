package backend.academy.linktracker.scrapper.configuration.resilience.backoff;

import backend.academy.linktracker.scrapper.properties.HttpResilienceProperties;
import backend.academy.linktracker.scrapper.properties.enums.BackoffStrategy;
import io.github.resilience4j.core.IntervalFunction;
import org.springframework.stereotype.Component;

@Component
public class ConstantRetryBackoffStrategy implements RetryBackoffStrategy {

    @Override
    public boolean supports(BackoffStrategy strategy) {
        return strategy == BackoffStrategy.CONSTANT;
    }

    @Override
    public IntervalFunction intervalFunction(HttpResilienceProperties.Retry props) {
        return IntervalFunction.of(props.getWaitDuration());
    }
}
