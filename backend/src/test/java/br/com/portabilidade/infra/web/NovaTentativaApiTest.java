package br.com.portabilidade.infra.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.portabilidade.aplicacao.porta.ResultadoConsulta;
import br.com.portabilidade.aplicacao.porta.ResultadoRegistro.Aceito;
import br.com.portabilidade.aplicacao.porta.ResultadoRegistro.Recusado;
import br.com.portabilidade.dominio.operacao.MotivoRejeicao;
import br.com.portabilidade.dominio.operacao.TipoFalha;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class NovaTentativaApiTest extends TesteDeAcompanhamento {

    @Test
    void operacaoComFalhaEhMarcadaSemChamarACentral() {
        String id = criarOperacaoComFalhaNoEnvio();
        clearInvocations(central);
        avancarSegundos(60);

        MvcTestResult resposta = tentarNovamente(id);

        assertThat(resposta).hasStatus(202);
        assertSituacaoDoAcompanhamento(resposta, "NOVA_TENTATIVA");
        assertThat(resposta).bodyJson().extractingPath("$.status").isEqualTo("PENDENTE");
        assertThat(resposta).bodyJson().extractingPath("$.eventos[2]").asMap()
                .containsEntry("tipo", "NOVA_TENTATIVA")
                .containsEntry("ocorridoEm", "2030-01-10T02:31:00Z");
        verifyNoInteractions(central);
    }

    @Test
    void respostaEhIgualAConsultaSeguinte() {
        String id = criarOperacaoComFalhaNoEnvio();

        MvcTestResult resposta = tentarNovamente(id);

        Map<String, Object> consultada = ler(consultarOperacao(id), "$");
        assertThat(resposta).bodyJson().extractingPath("$").isEqualTo(consultada);
    }

    @Test
    void semProtocoloReenviaComAMesmaChave() {
        String id = criarOperacaoComFalhaNoEnvio();
        clearInvocations(central);
        when(central.registrar(any())).thenReturn(new Aceito(PROTOCOLO));

        tentarNovamente(id);
        processarProntas();

        verify(central).registrar(argThat(pedido -> pedido.chaveIdempotencia().equals(UUID.fromString(CHAVE))));
        verify(central, never()).consultar(any());
        assertSituacaoDoAcompanhamento(consultarOperacao(id), "AUTOMATICO");
    }

    @Test
    void comProtocoloSoConsulta() {
        String id = criarOperacaoComProtocolo();
        pararOAcompanhamentoNaConsulta();
        clearInvocations(central);
        when(central.consultar(PROTOCOLO)).thenReturn(new ResultadoConsulta.Confirmada());

        tentarNovamente(id);
        processarProntas();

        verify(central).consultar(PROTOCOLO);
        verify(central, never()).registrar(any());
        assertThat(consultarOperacao(id)).bodyJson().extractingPath("$.status").isEqualTo("CONFIRMADA");
    }

    @Test
    void seFalharDeNovoVoltaAFalhaDeIntegracaoEAceitaOutraTentativa() {
        String id = criarOperacaoComFalhaNoEnvio();
        avancarSegundos(60);
        tentarNovamente(id);
        processarProntas();

        MvcTestResult depoisDaFalha = consultarOperacao(id);

        assertSituacaoDoAcompanhamento(depoisDaFalha, "FALHA_INTEGRACAO");
        assertThat(depoisDaFalha).bodyJson().extractingPath("$.acompanhamento.ultimaTentativaEm")
                .isEqualTo("2030-01-10T02:31:00Z");
        assertSituacaoDoAcompanhamento(tentarNovamente(id), "NOVA_TENTATIVA");
    }

    @Test
    void acompanhamentoAutomaticoRespondeSemEfeito() {
        String id = obterId(criarOperacao(CHAVE, pedidoDe("P01")));

        assertTentativaSemEfeito(id, "AUTOMATICO");
    }

    @Test
    void segundoCliqueRespondeSemEfeito() {
        String id = criarOperacaoComFalhaNoEnvio();
        tentarNovamente(id);

        assertTentativaSemEfeito(id, "NOVA_TENTATIVA");
    }

    @Test
    void operacaoConfirmadaDevolve409() {
        String id = criarOperacaoComProtocolo();
        when(central.consultar(PROTOCOLO)).thenReturn(new ResultadoConsulta.Confirmada());
        avancarSegundos(2);
        processarProntas();

        assertFinalizada(id);
    }

    @Test
    void operacaoRejeitadaDevolve409() {
        when(central.registrar(any())).thenReturn(new Recusado(MotivoRejeicao.naoInformado()));
        String id = obterId(criarOperacao(CHAVE, pedidoDe("P01")));
        processarProntas();

        assertFinalizada(id);
    }

    @ParameterizedTest
    @ValueSource(strings = {"00000000-0000-0000-0000-000000000099", "1-1-1-1-1", "abc"})
    void operacaoInexistenteDevolve404(String id) {
        assertRecusada(tentarNovamente(id), 404, "OPERACAO_NAO_ENCONTRADA");
    }

    @ParameterizedTest
    @ValueSource(strings = {"text/plain", "application/x-www-form-urlencoded", "multipart/form-data"})
    void tipoDeConteudoDeFormularioDevolve415SemMarcar(String tipo) {
        String id = criarOperacaoComFalhaNoEnvio();

        assertRecusada(tentarNovamenteComTipo(id, MediaType.valueOf(tipo)), 415, "REQUISICAO_INVALIDA");
        assertSituacaoDoAcompanhamento(consultarOperacao(id), "FALHA_INTEGRACAO");
    }

    @Test
    void semTipoDeConteudoDevolve415SemMarcar() {
        String id = criarOperacaoComFalhaNoEnvio();

        assertRecusada(tentarNovamenteSemCorpo(id), 415, "REQUISICAO_INVALIDA");
        assertSituacaoDoAcompanhamento(consultarOperacao(id), "FALHA_INTEGRACAO");
    }

    private void pararOAcompanhamentoNaConsulta() {
        when(central.consultar(PROTOCOLO))
                .thenReturn(new ResultadoConsulta.Falha(TipoFalha.RECUSA_TECNICA, DETALHE_DA_FALHA));
        avancarSegundos(2);
        processarProntas();
    }

    // Se a versão mudasse, o processador descartaria o resultado da chamada que estivesse fazendo.
    private void assertTentativaSemEfeito(String id, String situacao) {
        int eventosAntes = banco.contarEventos();
        long versaoAntes = banco.obterVersao(UUID.fromString(id));

        MvcTestResult resposta = tentarNovamente(id);

        assertThat(resposta).hasStatus(202);
        assertSituacaoDoAcompanhamento(resposta, situacao);
        assertThat(banco.contarEventos()).isEqualTo(eventosAntes);
        assertThat(banco.obterVersao(UUID.fromString(id))).isEqualTo(versaoAntes);
    }

    private void assertFinalizada(String id) {
        int eventosAntes = banco.contarEventos();

        assertRecusada(tentarNovamente(id), 409, "OPERACAO_FINALIZADA");
        assertThat(banco.contarEventos()).isEqualTo(eventosAntes);
    }
}
