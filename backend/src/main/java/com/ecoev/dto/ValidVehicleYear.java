package com.ecoev.dto;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Validates that a vehicle manufacture year is between 1990 and the current year + 1.
 */
@Documented
@Constraint(validatedBy = VehicleYearValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidVehicleYear {

    String message() default "Vehicle year must be between 1990 and next year";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
