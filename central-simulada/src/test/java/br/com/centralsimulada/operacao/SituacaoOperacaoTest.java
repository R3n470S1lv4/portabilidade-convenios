package br.com.centralsimulada.operacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

class SituacaoOperacaoTest {

    @Test
    void situacoesSemRejeicaoTemMotivoNuloNoJson() {
        assertThat(json(SituacaoOperacao.pendente())).isEqualTo("{\"status\":\"PENDENTE\",\"motivoRejeicao\":null}");
        assertThat(json(SituacaoOperacao.confirmada()))
                .isEqualTo("{\"status\":\"CONFIRMADA\",\"motivoRejeicao\":null}");
    }

    @Test
    void rejeitadaLevaOMotivoAoJson() {
        assertThat(json(SituacaoOperacao.rejeitada("motivo")))
                .isEqualTo("{\"status\":\"REJEITADA\",\"motivoRejeicao\":\"motivo\"}");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " "})
    void rejeicaoExigeMotivo(String motivo) {
        assertThatExceptionOfType(SituacaoOperacaoInvalidaException.class)
                .isThrownBy(() -> SituacaoOperacao.rejeitada(motivo));
    }

    private static String json(SituacaoOperacao situacao) {
        SituacaoResposta resposta = SituacaoResposta.de(situacao);
        return JsonMapper.shared().writeValueAsString(resposta);
    }
}
