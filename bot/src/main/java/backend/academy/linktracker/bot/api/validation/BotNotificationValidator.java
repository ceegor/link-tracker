package backend.academy.linktracker.bot.api.validation;

import backend.academy.linktracker.bot.api.dto.BotNotification;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class BotNotificationValidator {

    private final Validator validator;

    public BotNotificationValidator(Validator validator) {
        this.validator = validator;
    }

    public void validate(BotNotification notification) {
        Set<ConstraintViolation<BotNotification>> violations = validator.validate(notification);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
    }
}
