package br.com.portabilidade.infra.log;

import java.sql.SQLException;
import java.util.Optional;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.slf4j.Logger;
import org.springframework.core.NestedExceptionUtils;

/** Registra erros inesperados sem a mensagem, que pode trazer dados sensíveis, como o valor recusado pelo banco. */
public final class LogDeErros {

    private LogDeErros() {
    }

    /** Registra o tipo do erro, os códigos do banco, se houver, e a causa de origem com a pilha. */
    public static void registrarSemAMensagem(Logger log, String oQueFalhou, Throwable erro) {
        Throwable causa = NestedExceptionUtils.getMostSpecificCause(erro);
        Throwable semMensagem = new Throwable(causa.getClass().getName());
        semMensagem.setStackTrace(causa.getStackTrace());
        log.error("{}: {}{}", oQueFalhou, erro.getClass().getName(), descreverErroSql(erro), semMensagem);
    }

    /** Devolve só os códigos do banco, ou vazio se a falha não veio dele. */
    private static String descreverErroSql(Throwable erro) {
        return buscarErroSql(erro)
                .map(sql -> " (SQLState " + sql.getSQLState() + ", código " + sql.getErrorCode() + ")")
                .orElse("");
    }

    private static Optional<SQLException> buscarErroSql(Throwable erro) {
        return Optional.ofNullable(ExceptionUtils.throwableOfType(erro, SQLException.class));
    }
}
