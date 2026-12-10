package com.example.christmas.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Rejects text that carries a web address. {@code null} passes; combine with {@code @NotBlank}. */
@Documented
@Constraint(validatedBy = NoLinksValidator.class)
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT,
        ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface NoLinks {

    String message() default "Links are not allowed";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
