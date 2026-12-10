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

/** Número de banco, agência ou conta. O X é dígito verificador em alguns bancos. */
@NotNull
@Pattern(regexp = "^[0-9Xx.-]{1,20}$")
@ReportAsSingleViolation
@Constraint(validatedBy = {})
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@interface DadoBancario {

    String message() default "deve ter de 1 a 20 caracteres: números, X, ponto ou hífen";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
