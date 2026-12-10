package br.com.portabilidade.infra.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import br.com.portabilidade.aplicacao.porta.ResultadoConsulta;
import br.com.portabilidade.aplicacao.porta.ResultadoRegistro.Recusado;
import br.com.portabilidade.dominio.operacao.MotivoRejeicao;
import jakarta.persistence.EntityManagerFactory;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class ConsultaDeOperacoesApiTest extends TesteDeAcompanhamento {

    @Autowired
    private EntityManagerFactory fabricaDeSessoes;

    @Test
    void painelSemOperacoesDevolveListaVazia() {
        assertThat(listarOperacoes()).hasStatus(200).bodyJson().isStrictlyEqualTo("{\"operacoes\": []}");
    }

    @Test
    void painelListaDaMaisRecenteParaAMaisAntiga() {
        String antiga = obterId(criarOperacao(CHAVE, pedidoDe("P01", "P02")));
        avancarSegundos(60);
        String recente = obterId(criarOperacao(OUTRA_CHAVE, pedidoDe("P03")));

        assertThat(listarOperacoes()).hasStatus(200).bodyJson().isStrictlyEqualTo("""
                {"operacoes": [
                  {"id": "%s", "beneficiarioId": "BENEF-001", "quantidadeParcelas": 1, "valorTotal": 300.30,
                   "status": "PENDENTE", "situacaoAcompanhamento": "AUTOMATICO",
                   "criadaEm": "2030-01-10T02:31:00Z"},
                  {"id": "%s", "beneficiarioId": "BENEF-001", "quantidadeParcelas": 2, "valorTotal": 300.30,
                   "status": "PENDENTE", "situacaoAcompanhamento": "AUTOMATICO",
                   "criadaEm": "2030-01-10T02:30:00Z"}]}
                """.formatted(recente, antiga));
    }

    @Test
    void painelSinalizaAFalhaDeIntegracao() {
        criarOperacaoComFalhaNoEnvio();

        assertThat(listarOperacoes()).bodyJson().extractingPath("$.operacoes[0].situacaoAcompanhamento")
                .isEqualTo("FALHA_INTEGRACAO");
    }

    @Test
    void painelFazUmaSoConsultaAoBanco() {
        criarOperacao(CHAVE, pedidoDe("P01", "P02"));
        criarOperacao(OUTRA_CHAVE, pedidoDe("P03"));

        long consultas = contarConsultasAoBanco(this::listarOperacoes);

        assertThat(consultas).isEqualTo(1);
    }

    @Test
    void painelNaoMostraAContaNemLiberaALeituraPorOutroSite() {
        criarOperacao(CHAVE, pedidoDe("P01"));

        MvcTestResult resposta = consultarDeOutroSite("/api/operacoes");

        assertThat(resposta).headers().doesNotContainHeader("Access-Control-Allow-Origin");
        assertThat(resposta).bodyText().doesNotContain(CONTA);
    }

    @Test
    void operacaoConfirmadaMostraATrilhaEmOrdemEAContaVigente() {
        String id = criarOperacaoComProtocolo();
        avancarSegundos(2);
        when(central.consultar(PROTOCOLO)).thenReturn(new ResultadoConsulta.Confirmada());
        processarProntas();

        assertThat(consultarOperacao(id)).hasStatus(200).bodyJson().isStrictlyEqualTo("""
                {"id": "%s", "beneficiarioId": "BENEF-001", "status": "CONFIRMADA", "protocolo": "PROT-1",
                 "motivoRejeicao": null, "criadaEm": "2030-01-10T02:30:00Z", "valorTotal": 100.10,
                 "parcelas": [
                   {"parcelaId": "P01", "convenioId": "CONV-A", "valor": 100.10, "dataDesconto": "2030-02-05"}],
                 "contaRecebimento": {"banco": "001", "agencia": "0001", "contaMascarada": "****-4",
                   "situacao": "VIGENTE"},
                 "acompanhamento": {"situacao": "ENCERRADO", "ultimaTentativaEm": "2030-01-10T02:30:02Z"},
                 "eventos": [
                   {"ocorridoEm": "2030-01-10T02:30:00Z", "tipo": "OPERACAO_SOLICITADA", "tipoFalha": null,
                    "statusAnterior": null, "statusNovo": "PENDENTE", "detalhe": null},
                   {"ocorridoEm": "2030-01-10T02:30:00Z", "tipo": "PROTOCOLO_RECEBIDO", "tipoFalha": null,
                    "statusAnterior": null, "statusNovo": null, "detalhe": "PROT-1"},
                   {"ocorridoEm": "2030-01-10T02:30:02Z", "tipo": "CONFIRMADA", "tipoFalha": null,
                    "statusAnterior": "PENDENTE", "statusNovo": "CONFIRMADA", "detalhe": null},
                   {"ocorridoEm": "2030-01-10T02:30:02Z", "tipo": "CONTA_ATUALIZADA", "tipoFalha": null,
                    "statusAnterior": null, "statusNovo": null, "detalhe": null}]}
                """.formatted(id));
    }

    @Test
    void operacaoPendenteMostraAContaSolicitada() {
        String id = obterId(criarOperacao(CHAVE, pedidoDe("P01")));

        assertSituacaoDaConta(id, "SOLICITADA");
    }

    @Test
    void operacaoRejeitadaMostraOMotivoEAContaNaoAplicada() {
        when(central.registrar(any())).thenReturn(new Recusado(MotivoRejeicao.informado("Margem insuficiente")));
        String id = obterId(criarOperacao(CHAVE, pedidoDe("P01")));
        processarProntas();

        assertSituacaoDaConta(id, "NAO_APLICADA");
        assertThat(consultarOperacao(id)).bodyJson().extractingPath("$.motivoRejeicao")
                .isEqualTo("Margem insuficiente");
    }

    @Test
    void eventosSaemEmOrdemCronologicaMesmoQueGravadosForaDela() {
        String id = obterId(criarOperacao(CHAVE, pedidoDe("P01")));
        banco.incluirEvento(UUID.fromString(id), "FALHA_INTEGRACAO", AGORA.minusSeconds(1));

        assertThat(lerTiposDosEventos(consultarOperacao(id)))
                .containsExactly("FALHA_INTEGRACAO", "OPERACAO_SOLICITADA");
    }

    @Test
    void eventosAnterioresPermanecemIdenticosDepoisDeOutros() {
        String id = criarOperacaoComFalhaNoEnvio();
        List<Map<String, Object>> antes = lerEventos(consultarOperacao(id));

        avancarSegundos(60);
        tentarNovamente(id);
        processarProntas();

        List<Map<String, Object>> depois = lerEventos(consultarOperacao(id));
        assertThat(depois).hasSizeGreaterThan(antes.size()).startsWith(antes.toArray(Map[]::new));
    }

    @ParameterizedTest
    @CsvSource({
        "PUT, '', 405", "PATCH, '', 405", "DELETE, '', 405",
        "POST, /eventos, 404", "PUT, /eventos, 404", "DELETE, /eventos, 404", "DELETE, /eventos/1, 404"
    })
    void naoHaComoAlterarNemApagarEventos(String metodo, String complemento, int status) {
        String id = obterId(criarOperacao(CHAVE, pedidoDe("P01")));

        MvcTestResult resposta = enviar(HttpMethod.valueOf(metodo), "/api/operacoes/" + id + complemento);

        assertRecusada(resposta, status, "REQUISICAO_INVALIDA");
        assertThat(banco.contarEventos()).isEqualTo(1);
    }

    @Test
    void detalheNaoMostraContaCompletaNemChaves() {
        String id = criarOperacaoComFalhaNoEnvio();

        assertThat(consultarOperacao(id)).hasStatus(200).bodyText()
                .doesNotContain(CONTA, CHAVE)
                .doesNotContainIgnoringCase("assinatura");
    }

    @ParameterizedTest
    @ValueSource(strings = {"00000000-0000-0000-0000-000000000099", "1-1-1-1-1", "abc"})
    void operacaoInexistenteDevolve404(String id) {
        assertRecusada(consultarOperacao(id), 404, "OPERACAO_NAO_ENCONTRADA");
    }

    private void assertSituacaoDaConta(String id, String situacao) {
        assertThat(consultarOperacao(id)).hasStatus(200).bodyJson()
                .extractingPath("$.contaRecebimento.situacao").isEqualTo(situacao);
    }

    private long contarConsultasAoBanco(Runnable acao) {
        Statistics estatisticas = fabricaDeSessoes.unwrap(SessionFactory.class).getStatistics();
        estatisticas.setStatisticsEnabled(true);
        estatisticas.clear();
        try {
            acao.run();
            return estatisticas.getPrepareStatementCount();
        } finally {
            estatisticas.setStatisticsEnabled(false);
        }
    }
}
