package br.com.portabilidade.infra.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import br.com.portabilidade.aplicacao.porta.FalhaCentralException;
import br.com.portabilidade.dominio.operacao.TipoFalha;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class ErrosDaApiTest extends TesteDaApi {

    private static final String DETALHE_TECNICO = "detalhe-tecnico-de-teste";

    @Test
    void dadosInvalidosInformamOCampoEAMensagem() {
        MvcTestResult resposta = registrarAutorizacao("BENEF-001", "A/B");

        assertProblema(resposta, 400, "VALIDACAO");
        assertThat(resposta).bodyJson().extractingPath("$.campos").isEqualTo(List.of(Map.of(
                "campo", "convenioId",
                "mensagem", "deve ter de 1 a 50 caracteres: letras sem acento, números, hífen ou sublinhado")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "null",
        "{\"beneficiarioId\":", "[]", "{\"beneficiarioId\": {\"detalhe-tecnico-de-teste\": 1}}"})
    void corpoIlegivelDevolveValidacaoSemCampos(String corpo) {
        MvcTestResult resposta = registrarAutorizacao(corpo);

        assertProblema(resposta, 400, "VALIDACAO");
        assertThat(resposta).bodyJson().extractingPath("$.campos").isEqualTo(List.of());
    }

    @Test
    void semAutorizacaoOrientaRegistrarOOptIn() {
        MvcTestResult resposta = consultarAgenda("BENEF-001");

        assertProblema(resposta, 403, "SEM_AUTORIZACAO");
        assertThat(resposta).bodyJson().extractingPath("$.detail").asString().contains("Registre a autorização");
    }

    @ParameterizedTest
    @CsvSource({
        "INDISPONIBILIDADE, 503, CENTRAL_INDISPONIVEL",
        "TIMEOUT, 504, CENTRAL_TIMEOUT",
        "RESPOSTA_INESPERADA, 502, CENTRAL_RESPOSTA_INESPERADA",
        "RECUSA_TECNICA, 502, CENTRAL_RESPOSTA_INESPERADA"
    })
    @ExtendWith(OutputCaptureExtension.class)
    void falhaDaCentralVaiSoParaOLog(TipoFalha tipo, int status, String codigo, CapturedOutput saida) {
        when(central.autorizar(any(), any())).thenThrow(new FalhaCentralException(tipo, DETALHE_TECNICO));

        assertProblema(registrarAutorizacao("BENEF-001", "CONV-A"), status, codigo);
        assertThat(saida).contains(tipo.name()).contains(DETALHE_TECNICO);
    }

    // A mensagem de uma exceção pode trazer dados, como o valor recusado pelo banco.
    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void erroInesperadoNaoRevelaAMensagemNaRespostaNemNoLog(CapturedOutput saida) {
        when(central.autorizar(any(), any())).thenThrow(new IllegalStateException(DETALHE_TECNICO));

        assertProblema(registrarAutorizacao("BENEF-001", "CONV-A"), 500, "ERRO_INTERNO");
        assertThat(saida).contains("IllegalStateException").doesNotContain(DETALHE_TECNICO);
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void erroInesperadoRegistraNoLogAClasseExternaEADaCausa(CapturedOutput saida) {
        IllegalArgumentException causa = new IllegalArgumentException(DETALHE_TECNICO);
        when(central.autorizar(any(), any())).thenThrow(new IllegalStateException(DETALHE_TECNICO, causa));

        assertProblema(registrarAutorizacao("BENEF-001", "CONV-A"), 500, "ERRO_INTERNO");
        assertThat(saida).contains("IllegalStateException", "IllegalArgumentException")
                .doesNotContain("SQLState", DETALHE_TECNICO);
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void erroDoBancoRegistraNoLogSoAClasseEOsCodigos(CapturedOutput saida) {
        SQLException recusaDoBanco = new SQLException(DETALHE_TECNICO, "22001", 22001);
        when(central.autorizar(any(), any()))
                .thenThrow(new DataIntegrityViolationException(DETALHE_TECNICO, recusaDoBanco));

        assertProblema(registrarAutorizacao("BENEF-001", "CONV-A"), 500, "ERRO_INTERNO");
        assertThat(saida)
                .contains("DataIntegrityViolationException", "SQLState 22001", "código 22001")
                .doesNotContain(DETALHE_TECNICO);
    }

    @Test
    void caminhoInexistenteContinuaSendo404() {
        assertProblema(consultar("/api/inexistente"), 404, "REQUISICAO_INVALIDA");
    }

    @Test
    void metodoNaoPermitidoContinuaSendo405() {
        MvcTestResult resposta = consultar("/api/autorizacoes");

        assertProblema(resposta, 405, "REQUISICAO_INVALIDA");
        assertThat(resposta).headers().hasValue("Allow", "POST");
    }

    @Test
    void formatoNaoSuportadoContinuaSendo415() {
        assertProblema(registrarAutorizacaoEmTextoPuro("detalhe-tecnico-de-teste"), 415, "REQUISICAO_INVALIDA");
    }

    private static void assertProblema(MvcTestResult resposta, int status, String codigo) {
        assertThat(resposta).hasStatus(status).hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(resposta).bodyJson().hasPathSatisfying("$.status", valor -> valor.assertThat().isEqualTo(status));
        assertThat(resposta).bodyJson().hasPathSatisfying("$.codigo", valor -> valor.assertThat().isEqualTo(codigo));
        assertThat(resposta).bodyJson().extractingPath("$.title").asString().isNotBlank();
        assertThat(resposta).bodyJson().extractingPath("$.detail").asString().isNotBlank();
        assertThat(resposta).bodyText().doesNotContain(DETALHE_TECNICO, "Exception", "br.com.portabilidade");
    }
}
