package com.example.christmas.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class NoLinksValidator implements ConstraintValidator<NoLinks, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return !Links.contains(value);
    }
}
