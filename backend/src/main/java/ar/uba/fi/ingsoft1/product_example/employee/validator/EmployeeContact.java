package ar.uba.fi.ingsoft1.product_example.employee.validator;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = EmployeeContactValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface EmployeeContact {
    String message() default "El contacto debe ser un email o teléfono válido";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
