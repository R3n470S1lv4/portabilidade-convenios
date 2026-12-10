package br.com.portabilidade.infra.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import br.com.portabilidade.aplicacao.ProcessarOperacao;
import br.com.portabilidade.aplicacao.porta.FilaDeOperacoes;
import br.com.portabilidade.aplicacao.porta.ResultadoRegistro;
import br.com.portabilidade.aplicacao.porta.ResultadoRegistro.Aceito;
import br.com.portabilidade.aplicacao.porta.VersaoDaOperacao;
import br.com.portabilidade.dominio.operacao.TipoFalha;
import com.jayway.jsonpath.JsonPath;
import java.io.UnsupportedEncodingException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Base dos testes de consulta e nova tentativa: o teste decide quando o processador trabalha. */
abstract class TesteDeAcompanhamento extends TesteDeOperacoes {

    static final String PROTOCOLO = "PROT-1";
    static final String DETALHE_DA_FALHA = "detalhe de teste";

    private static final int LOTE = 10;

    @Autowired
    private FilaDeOperacoes fila;

    @Autowired
    private ProcessarOperacao processarOperacao;

    String criarOperacaoComProtocolo() {
        when(central.registrar(any())).thenReturn(new Aceito(PROTOCOLO));
        String id = obterId(criarOperacao(CHAVE, pedidoDe("P01")));
        processarProntas();
        return id;
    }

    /** A recusa técnica para o acompanhamento já na primeira falha. */
    String criarOperacaoComFalhaNoEnvio() {
        when(central.registrar(any()))
                .thenReturn(new ResultadoRegistro.Falha(TipoFalha.RECUSA_TECNICA, DETALHE_DA_FALHA));
        String id = obterId(criarOperacao(CHAVE, pedidoDe("P01")));
        processarProntas();
        return id;
    }

    void processarProntas() {
        for (VersaoDaOperacao pronta : fila.buscarProntas(relogio.instant(), LOTE)) {
            processarOperacao.processar(pronta);
        }
    }

    void avancarSegundos(long segundos) {
        relogio.avancar(Duration.ofSeconds(segundos));
    }

    void assertSituacaoDoAcompanhamento(MvcTestResult resposta, String situacao) {
        assertThat(resposta).bodyJson().extractingPath("$.acompanhamento.situacao").isEqualTo(situacao);
    }

    static List<String> lerTiposDosEventos(MvcTestResult resposta) {
        return ler(resposta, "$.eventos[*].tipo");
    }

    static List<Map<String, Object>> lerEventos(MvcTestResult resposta) {
        return ler(resposta, "$.eventos");
    }

    static <T> T ler(MvcTestResult resposta, String caminho) {
        try {
            return JsonPath.read(resposta.getResponse().getContentAsString(), caminho);
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }
}
