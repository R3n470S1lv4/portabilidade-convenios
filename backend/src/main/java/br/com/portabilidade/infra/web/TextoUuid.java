package br.com.portabilidade.infra.web;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** UUID por extenso. A conversão do Java não basta: ela aceita textos incompletos, como 1-1-1-1-1. */
@NotNull
@Pattern(regexp = "^[0-9A-Fa-f]{8}(-[0-9A-Fa-f]{4}){3}-[0-9A-Fa-f]{12}$")
@ReportAsSingleViolation
@Constraint(validatedBy = {})
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@interface TextoUuid {

    String message() default "deve ser um UUID";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
