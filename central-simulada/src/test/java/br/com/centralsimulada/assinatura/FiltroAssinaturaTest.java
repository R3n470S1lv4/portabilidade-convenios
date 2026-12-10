package br.com.centralsimulada.assinatura;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.centralsimulada.RelogioDeTeste;
import br.com.centralsimulada.config.ChaveAssinatura;
import br.com.centralsimulada.config.ChaveDeTeste;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class FiltroAssinaturaTest {

    private static final String CAMINHO = "/autorizacoes";
    private static final String CORPO = "{\"nome\":\"ação\"}";

    private static final int LIMITE_DO_CORPO = 64 * 1024;

    private final RelogioDeTeste relogio = new RelogioDeTeste();
    private final Assinador assinador = new Assinador(new ChaveAssinatura(ChaveDeTeste.aleatoria(64)));
    private final FiltroAssinatura filtro = new FiltroAssinatura(assinador, relogio);
    private final String correlacao = UUID.randomUUID().toString();
    private final MockHttpServletResponse resposta = new MockHttpServletResponse();

    @Test
    void requisicaoValidaSegueComOCorpoLegivel() throws Exception {
        AtomicReference<String> corpoLido = new AtomicReference<>();

        filtro.doFilter(requisicaoValida(), resposta, (req, res) ->
                corpoLido.set(new String(req.getInputStream().readAllBytes(), StandardCharsets.UTF_8)));

        assertThat(corpoLido).hasValue(CORPO);
    }

    @ParameterizedTest
    @ValueSource(strings = {"X-Timestamp", "X-Correlacao", "X-Assinatura"})
    void recusaSemCabecalho(String cabecalho) throws Exception {
        MockHttpServletRequest requisicao = requisicaoValida();
        requisicao.removeHeader(cabecalho);

        assertRecusada(requisicao);
    }

    @ParameterizedTest
    @ValueSource(strings = {"X-Timestamp", "X-Correlacao", "X-Assinatura", "Idempotency-Key"})
    void recusaCabecalhoRepetido(String cabecalho) throws Exception {
        MockHttpServletRequest requisicao = requisicaoComChave("chave-1");
        requisicao.addHeader(cabecalho, "repetido");

        assertRecusada(requisicao);
    }

    @Test
    void aceitaUmaChaveDeIdempotencia() throws Exception {
        filtro.doFilter(requisicaoComChave("chave-1"), resposta, responde(202));

        assertRespostaAssinada(202, "corpo");
    }

    @ParameterizedTest
    @ValueSource(strings = {"X-Timestamp", "X-Correlacao", "X-Assinatura"})
    void recusaSemCabecalhoSemLerOCorpo(String cabecalho) throws Exception {
        MockHttpServletRequest requisicao = requisicaoValida();
        requisicao.removeHeader(cabecalho);

        assertRecusada(requisicao);
        assertThat(bytesNaoLidos(requisicao)).isEqualTo(requisicao.getContentLength());
    }

    @Test
    void recusaTimestampVencidoSemLerOCorpo() throws Exception {
        MockHttpServletRequest requisicao = requisicaoAssinada(String.valueOf(agora() - 301), correlacao);

        assertRecusada(requisicao);
        assertThat(bytesNaoLidos(requisicao)).isEqualTo(requisicao.getContentLength());
    }

    @Test
    void recusaCorpoAcimaDoLimiteSemLerORestante() throws Exception {
        int excedente = 1000;
        MockHttpServletRequest requisicao = requisicaoComCorpo(new byte[LIMITE_DO_CORPO + excedente]);

        assertRecusada(requisicao);
        assertThat(bytesNaoLidos(requisicao)).isEqualTo(excedente - 1);
    }

    @Test
    void aceitaCorpoNoLimite() throws Exception {
        filtro.doFilter(requisicaoComCorpo(new byte[LIMITE_DO_CORPO]), resposta, responde(200));

        assertRespostaAssinada(200, "corpo");
    }

    @Test
    void recusaCorrelacaoEmBrancoMesmoAssinada() throws Exception {
        assertRecusada(requisicaoAssinada(String.valueOf(agora()), " "));
    }

    @Test
    void recusaCorpoAdulterado() throws Exception {
        MockHttpServletRequest requisicao = requisicaoValida();
        requisicao.setContent((CORPO + " ").getBytes(StandardCharsets.UTF_8));

        assertRecusada(requisicao);
    }

    @Test
    void recusaCaminhoAdulterado() throws Exception {
        MockHttpServletRequest requisicao = requisicaoValida();
        requisicao.setRequestURI("/outro");

        assertRecusada(requisicao);
    }

    @Test
    void recusaChaveDeIdempotenciaAdulterada() throws Exception {
        MockHttpServletRequest requisicao = requisicaoValida();
        requisicao.addHeader("Idempotency-Key", "incluida-depois");

        assertRecusada(requisicao);
    }

    @Test
    void recusaAssinaturaDeOutraChave() throws Exception {
        MockHttpServletRequest requisicao = requisicaoValida();
        requisicao.removeHeader("X-Assinatura");
        requisicao.addHeader("X-Assinatura",
                new Assinador(new ChaveAssinatura(ChaveDeTeste.aleatoria(64))).assinar(textoDa(requisicao)));

        assertRecusada(requisicao);
    }

    @ParameterizedTest
    @ValueSource(longs = {-301, 301})
    void recusaTimestampForaDaJanela(long diferenca) throws Exception {
        assertRecusada(requisicaoAssinada(String.valueOf(agora() + diferenca), correlacao));
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "1.5", "99999999999999999999", "9223372036854775807", "-9223372036854775808"})
    void recusaTimestampInvalido(String timestamp) throws Exception {
        assertRecusada(requisicaoAssinada(timestamp, correlacao));
    }

    @ParameterizedTest
    @ValueSource(longs = {-300, 300})
    void aceitaTimestampNoLimiteDaJanela(long diferenca) throws Exception {
        filtro.doFilter(requisicaoAssinada(String.valueOf(agora() + diferenca), correlacao), resposta, responde(200));

        assertRespostaAssinada(200, "corpo");
    }

    @ParameterizedTest
    @ValueSource(ints = {200, 201, 202, 503})
    void assinaResposta(int codigo) throws Exception {
        filtro.doFilter(requisicaoValida(), resposta, responde(codigo));

        assertRespostaAssinada(codigo, "corpo");
    }

    @Test
    void assinaRespostaSemCorpoComRetryAfter() throws Exception {
        filtro.doFilter(requisicaoValida(), resposta, (req, res) -> {
            ((HttpServletResponse) res).setStatus(204);
            ((HttpServletResponse) res).setHeader("Retry-After", "2");
        });

        assertThat(resposta.getHeader("Retry-After")).isEqualTo("2");
        assertRespostaAssinada(204, "");
    }

    @Test
    void assinaErroEnviadoComSendError() throws Exception {
        filtro.doFilter(requisicaoValida(), resposta, (req, res) -> {
            res.getOutputStream().print("descartado");
            ((HttpServletResponse) res).sendError(404, "detalhe interno");
        });

        assertRespostaAssinada(404, "");
    }

    @Test
    void assinaFalhaInesperadaComo500SemDetalhes() throws Exception {
        filtro.doFilter(requisicaoValida(), resposta, (req, res) -> {
            res.getOutputStream().print("descartado");
            throw new IllegalStateException("detalhe interno");
        });

        assertRespostaAssinada(500, "");
    }

    private void assertRecusada(MockHttpServletRequest requisicao) throws Exception {
        filtro.doFilter(requisicao, resposta, (req, res) -> {
            throw new AssertionError("requisição inválida não deveria passar do filtro");
        });

        assertThat(resposta.getStatus()).isEqualTo(401);
        assertThat(resposta.getContentAsString()).isEmpty();
    }

    private void assertRespostaAssinada(int codigo, String corpo) throws Exception {
        assertThat(resposta.getStatus()).isEqualTo(codigo);
        assertThat(resposta.getContentAsString()).isEqualTo(corpo);
        assertThat(resposta.getErrorMessage()).isNull();
        assertThat(resposta.getHeader("X-Correlacao")).isEqualTo(correlacao);
        assertThat(resposta.getHeader("X-Timestamp")).isEqualTo(String.valueOf(agora()));
        assertThat(resposta.getHeader("X-Assinatura")).isEqualTo(assinador.assinar(TextoAssinado.daResposta(
                codigo, correlacao, String.valueOf(agora()), resposta.getHeader("Retry-After"),
                resposta.getContentAsByteArray())));
    }

    private static FilterChain responde(int codigo) {
        return (req, res) -> {
            ((HttpServletResponse) res).setStatus(codigo);
            res.getOutputStream().print("corpo");
            res.flushBuffer();
        };
    }

    private MockHttpServletRequest requisicaoValida() {
        return requisicaoAssinada(String.valueOf(agora()), correlacao);
    }

    private MockHttpServletRequest requisicaoAssinada(String timestamp, String correlacao) {
        MockHttpServletRequest requisicao = new MockHttpServletRequest("POST", CAMINHO);
        requisicao.setContent(CORPO.getBytes(StandardCharsets.UTF_8));
        requisicao.addHeader("X-Timestamp", timestamp);
        requisicao.addHeader("X-Correlacao", correlacao);
        requisicao.addHeader("X-Assinatura", assinador.assinar(textoDa(requisicao)));
        return requisicao;
    }

    private MockHttpServletRequest requisicaoComChave(String chave) {
        String timestamp = String.valueOf(agora());
        MockHttpServletRequest requisicao = new MockHttpServletRequest("POST", CAMINHO);
        requisicao.setContent(CORPO.getBytes(StandardCharsets.UTF_8));
        requisicao.addHeader("X-Timestamp", timestamp);
        requisicao.addHeader("X-Correlacao", correlacao);
        requisicao.addHeader("Idempotency-Key", chave);
        requisicao.addHeader("X-Assinatura", assinador.assinar(TextoAssinado.daRequisicao("POST", CAMINHO, timestamp,
                correlacao, chave, CORPO.getBytes(StandardCharsets.UTF_8))));
        return requisicao;
    }

    private MockHttpServletRequest requisicaoComCorpo(byte[] corpo) {
        String timestamp = String.valueOf(agora());
        MockHttpServletRequest requisicao = new MockHttpServletRequest("POST", CAMINHO);
        requisicao.setContent(corpo);
        requisicao.addHeader("X-Timestamp", timestamp);
        requisicao.addHeader("X-Correlacao", correlacao);
        requisicao.addHeader("X-Assinatura", assinador.assinar(
                TextoAssinado.daRequisicao("POST", CAMINHO, timestamp, correlacao, null, corpo)));
        return requisicao;
    }

    private static int bytesNaoLidos(MockHttpServletRequest requisicao) throws Exception {
        return requisicao.getInputStream().readAllBytes().length;
    }

    private static String textoDa(MockHttpServletRequest requisicao) {
        return TextoAssinado.daRequisicao("POST", CAMINHO, requisicao.getHeader("X-Timestamp"),
                requisicao.getHeader("X-Correlacao"), null, CORPO.getBytes(StandardCharsets.UTF_8));
    }

    private long agora() {
        return relogio.instant().getEpochSecond();
    }
}
