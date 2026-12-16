package payroll.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class DateValidator
        implements ConstraintValidator<ValidDate, String> {

    private DateCondition condition;

    @Override
    public void initialize(ValidDate constraintAnnotation) {
        this.condition = constraintAnnotation.condition();
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {

        if (value == null || value.isBlank()) {
            return true;
        }

        if (!value.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return false;
        }

        try {
            LocalDate date = LocalDate.parse(value);
            LocalDate today = LocalDate.now(context.getClockProvider().getClock());

            return switch (condition) {
                case NONE -> true;
                case PAST -> date.isBefore(today);
                case PAST_OR_PRESENT -> !date.isAfter(today);
                case FUTURE -> date.isAfter(today);
                case FUTURE_OR_PRESENT -> !date.isBefore(today);
            };

        } catch (DateTimeParseException e) {
            return false;
        }
    }
}