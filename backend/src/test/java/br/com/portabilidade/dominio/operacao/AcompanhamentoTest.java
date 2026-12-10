package br.com.portabilidade.dominio.operacao;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class AcompanhamentoTest {

    private static final Instant AGORA = Instant.parse("2030-01-10T15:00:00Z");

    @Test
    void naoRefazAcompanhamentoSemSituacaoOuSemInicio() {
        SituacaoAcompanhamento semSituacao = null;
        Instant semInicio = null;

        assertThatExceptionOfType(AcompanhamentoInvalidoException.class)
                .isThrownBy(() -> reconstruir(semSituacao, AGORA))
                .withMessageContaining("situacao");
        assertThatExceptionOfType(AcompanhamentoInvalidoException.class)
                .isThrownBy(() -> reconstruir(SituacaoAcompanhamento.AUTOMATICO, semInicio))
                .withMessageContaining("desde");
    }

    private static Acompanhamento reconstruir(SituacaoAcompanhamento situacao, Instant desde) {
        int falhasConsecutivas = 0;
        int consultasPendentes = 0;
        return Acompanhamento.reconstruir(situacao, falhasConsecutivas, consultasPendentes, desde, AGORA, AGORA);
    }
}
