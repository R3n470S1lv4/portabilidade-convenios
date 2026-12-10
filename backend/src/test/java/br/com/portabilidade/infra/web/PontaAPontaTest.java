package br.com.portabilidade.infra.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import br.com.portabilidade.aplicacao.porta.ResultadoConsulta;
import br.com.portabilidade.aplicacao.porta.ResultadoRegistro.Aceito;
import org.junit.jupiter.api.Test;

/** O caminho completo do operador, com todos os passos pela API e só a Central substituída. */
class PontaAPontaTest extends TesteDeAcompanhamento {

    private static final String OUTRO_BENEFICIARIO = "BENEF-002";

    @Test
    void daAutorizacaoAConfirmacao() {
        when(central.autorizar(OUTRO_BENEFICIARIO, "CONV-A")).thenReturn("AUT-1");
        when(central.consultarAgenda(OUTRO_BENEFICIARIO)).thenReturn(AGENDA);
        when(central.registrar(any())).thenReturn(new Aceito(PROTOCOLO));
        when(central.consultar(PROTOCOLO)).thenReturn(new ResultadoConsulta.Confirmada());

        assertRecusada(consultarAgenda(OUTRO_BENEFICIARIO), 403, "SEM_AUTORIZACAO");
        assertThat(registrarAutorizacao(OUTRO_BENEFICIARIO, "CONV-A")).hasStatus(201);
        assertThat(consultarAgenda(OUTRO_BENEFICIARIO)).hasStatus(200).bodyJson()
                .extractingPath("$.parcelas[0].elegivel").isEqualTo(true);

        String id = obterId(criarOperacao(CHAVE, pedidoDe("P01").replace(BENEFICIARIO, OUTRO_BENEFICIARIO)));
        assertStatusNoPainelENoDetalhe(id, "PENDENTE");
        assertThat(consultarAgenda(OUTRO_BENEFICIARIO)).bodyJson()
                .extractingPath("$.parcelas[0].motivoInelegibilidade").isEqualTo("EM_OPERACAO");

        processarProntas();
        avancarSegundos(2);
        processarProntas();

        assertStatusNoPainelENoDetalhe(id, "CONFIRMADA");
        assertThat(lerTiposDosEventos(consultarOperacao(id)))
                .containsExactly("OPERACAO_SOLICITADA", "PROTOCOLO_RECEBIDO", "CONFIRMADA", "CONTA_ATUALIZADA");
    }

    private void assertStatusNoPainelENoDetalhe(String id, String status) {
        assertThat(listarOperacoes()).bodyJson().extractingPath("$.operacoes[0].id").isEqualTo(id);
        assertThat(listarOperacoes()).bodyJson().extractingPath("$.operacoes[0].status").isEqualTo(status);
        assertThat(consultarOperacao(id)).bodyJson().extractingPath("$.status").isEqualTo(status);
    }
}
