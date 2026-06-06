package ar.uba.fi.ingsoft1.product_example.employee.validator;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class EmployeeContactValidator implements ConstraintValidator<EmployeeContact, String> {

    private static final String EMAIL_PATTERN = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$";
    private static final String PHONE_PATTERN = "^\\+?[0-9][0-9\\s().-]{6,19}$";

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        if (value.isBlank()) {
            return false;
        }
        String trimmedValue = value.trim();
        return trimmedValue.matches(EMAIL_PATTERN) || trimmedValue.matches(PHONE_PATTERN);
    }
}
