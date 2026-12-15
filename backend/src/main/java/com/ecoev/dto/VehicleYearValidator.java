package com.ecoev.dto;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.Year;

/**
 * Validator ensuring vehicle manufacture year lies within [1990, currentYear + 1].
 */
public class VehicleYearValidator implements ConstraintValidator<ValidVehicleYear, Integer> {

    private static final int MIN_YEAR = 1990;

    @Override
    public boolean isValid(Integer value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        int maxYear = Year.now().getValue() + 1;
        if (value >= MIN_YEAR && value <= maxYear) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(
                        "Vehicle year must be between " + MIN_YEAR + " and " + maxYear)
                .addConstraintViolation();
        return false;
    }
}
