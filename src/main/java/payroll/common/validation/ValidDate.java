package payroll.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = DateValidator.class)
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidDate {

    String message() default "올바른 날짜를 입력해주세요";

    DateCondition condition() default DateCondition.NONE;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}