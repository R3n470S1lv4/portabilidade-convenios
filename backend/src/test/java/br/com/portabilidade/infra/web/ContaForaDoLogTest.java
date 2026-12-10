package br.com.portabilidade.infra.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/** Com o nível geral em DEBUG, os frameworks registram os objetos que manipulam. */
class ContaForaDoLogTest extends TesteDeOperacoes {

    private static final String CONTA_INVALIDA = "conta-invalida-de-teste";

    @Autowired
    private LoggingSystem log;

    @BeforeEach
    void ligarDebug() {
        log.setLogLevel(LoggingSystem.ROOT_LOGGER_NAME, LogLevel.DEBUG);
    }

    @AfterEach
    void desligarDebug() {
        log.setLogLevel(LoggingSystem.ROOT_LOGGER_NAME, LogLevel.INFO);
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void contaNaoApareceNoLogNemEmDebug(CapturedOutput saida) {
        assertCriada(criarOperacao(CHAVE, pedidoDe("P01")));
        assertThat(criarOperacao(CHAVE, pedidoDe("P01"))).hasStatus(200);
        assertRecusada(criarOperacao(CHAVE, pedidoDe("P02")), 409, "CHAVE_IDEMPOTENCIA_CONFLITO");
        assertRecusada(criarOperacao(CHAVE, pedidoComConta(CONTA_INVALIDA, "P01")), 400, "VALIDACAO");

        assertThat(saida).contains("DEBUG");
        assertThat(saida.getAll().contains(CONTA)).as("conta no log").isFalse();
        assertThat(saida.getAll().contains(CONTA_INVALIDA)).as("conta inválida no log").isFalse();
    }
}
