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

/** Identificador que pode ir para a URL da Central sem mudar o caminho chamado. */
@NotNull
@Pattern(regexp = "^[A-Za-z0-9_-]{1,50}$")
@ReportAsSingleViolation
@Constraint(validatedBy = {})
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
@interface Identificador {

    String message() default "deve ter de 1 a 50 caracteres: letras sem acento, números, hífen ou sublinhado";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
