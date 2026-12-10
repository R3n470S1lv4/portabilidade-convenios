package br.com.portabilidade.infra.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Com o nível geral em DEBUG ou TRACE, os frameworks registram os objetos que manipulam. */
class ContaForaDoLogTest extends TesteDeOperacoes {

    private static final String CONTA_INVALIDA = "conta-invalida-de-teste";

    @Autowired
    private LoggingSystem log;

    @AfterEach
    void restaurarNivelDoLog() {
        log.setLogLevel(LoggingSystem.ROOT_LOGGER_NAME, LogLevel.INFO);
    }

    @ParameterizedTest
    @EnumSource(value = LogLevel.class, names = {"DEBUG", "TRACE"})
    @ExtendWith(OutputCaptureExtension.class)
    void contaNaoApareceNoLogNemNosNiveisDetalhados(LogLevel nivel, CapturedOutput saida) {
        log.setLogLevel(LoggingSystem.ROOT_LOGGER_NAME, nivel);

        assertCriada(criarOperacao(CHAVE, pedidoDe("P01")));
        MvcTestResult repetida = criarOperacao(CHAVE, pedidoDe("P01"));
        assertThat(repetida).hasStatus(200);
        assertThat(listarOperacoes()).hasStatus(200);
        assertThat(consultarOperacao(obterId(repetida))).hasStatus(200);
        assertThat(tentarNovamente(obterId(repetida))).hasStatus(202);
        assertRecusada(criarOperacao(CHAVE, pedidoDe("P02")), 409, "CHAVE_IDEMPOTENCIA_CONFLITO");
        assertRecusada(criarOperacao(CHAVE, pedidoComConta(CONTA_INVALIDA, "P01")), 400, "VALIDACAO");
        assertRecusada(criarOperacao(CHAVE, pedidoComContaEmTexto()), 400, "VALIDACAO");

        assertThat(saida).contains(nivel.name());
        assertThat(saida.getAll().contains(CONTA)).as("conta no log").isFalse();
        assertThat(saida.getAll().contains(CONTA_INVALIDA)).as("conta inválida no log").isFalse();
    }

    /** Com texto no lugar do objeto, o corpo é ilegível, e o texto vai para a mensagem da exceção. */
    private static String pedidoComContaEmTexto() {
        return """
                {"beneficiarioId": "BENEF-001", "parcelaIds": ["P01"], "contaRecebimento": "%s"}
                """.formatted(CONTA);
    }
}
