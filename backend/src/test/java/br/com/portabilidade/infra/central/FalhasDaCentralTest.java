package br.com.portabilidade.infra.central;

import static br.com.portabilidade.dominio.operacao.TipoFalha.INDISPONIBILIDADE;
import static br.com.portabilidade.dominio.operacao.TipoFalha.RECUSA_TECNICA;
import static br.com.portabilidade.dominio.operacao.TipoFalha.RESPOSTA_INESPERADA;
import static br.com.portabilidade.dominio.operacao.TipoFalha.TIMEOUT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import br.com.portabilidade.aplicacao.porta.CentralConvenios;
import br.com.portabilidade.aplicacao.porta.FalhaCentralException;
import br.com.portabilidade.aplicacao.porta.ResultadoConsulta;
import br.com.portabilidade.aplicacao.porta.ResultadoRegistro;
import br.com.portabilidade.dominio.operacao.TipoFalha;
import java.io.IOException;
import java.net.http.HttpConnectTimeoutException;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

class FalhasDaCentralTest extends TesteDaCentral {

    private static final Duration PRAZO_CURTO = Duration.ofMillis(200);

    @Test
    void conexaoRecusadaEhIndisponibilidade() {
        CentralConvenios cliente = central.cliente();
        central.close();

        assertThat(cliente.consultar("PROT-1"))
                .isEqualTo(consultaComFalha(INDISPONIBILIDADE, "erro de rede"));
    }

    @Test
    void erroDeRedeEhIndisponibilidade() {
        CentralConvenios cliente = clienteCujaConexaoFalhaCom(new IOException("conexão perdida"));

        assertThat(cliente.consultar("PROT-1"))
                .isEqualTo(consultaComFalha(INDISPONIBILIDADE, "erro de rede"));
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void origemDoErroDeRedeVaiParaOLogSemAMensagem(CapturedOutput saida) {
        CentralConvenios cliente = clienteCujaConexaoFalhaCom(new IOException("conexão perdida"));

        cliente.consultar("PROT-1");

        assertThat(saida).contains("Erro de rede ao chamar a Central: IOException");
        assertThat(saida).doesNotContain("conexão perdida", "PROT-1");
    }

    @ParameterizedTest
    @ValueSource(ints = {429, 500, 502, 503, 504, 599})
    void erroTemporarioEhIndisponibilidadeComOuSemAssinatura(int codigo) {
        ResultadoConsulta esperado = consultaComFalha(INDISPONIBILIDADE, "HTTP " + codigo);

        assertThat(consultar(RespostaDeTeste.semCorpo(codigo))).isEqualTo(esperado);
        assertThat(consultar(RespostaDeTeste.semCorpo(codigo).semAssinatura())).isEqualTo(esperado);
    }

    @Test
    void demoraParaResponderEhTimeout() {
        central.naoResponder();

        assertThat(central.clienteComTimeout(PRAZO_CURTO).consultar("PROT-1"))
                .isEqualTo(consultaComFalha(TIMEOUT, "tempo esgotado"));
    }

    @Test
    void demoraNoMeioDaRespostaEhTimeout() {
        central.iniciarRespostaSemConcluir(200);

        assertThat(central.clienteComTimeout(PRAZO_CURTO).consultar("PROT-1"))
                .isEqualTo(consultaComFalha(TIMEOUT, "tempo esgotado"));
    }

    @Test
    void demoraParaConectarEhTimeout() {
        CentralConvenios cliente = clienteCujaConexaoFalhaCom(new HttpConnectTimeoutException("sem conexão"));

        assertThat(cliente.consultar("PROT-1")).isEqualTo(consultaComFalha(TIMEOUT, "tempo esgotado"));
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 401, 403, 404, 409})
    void recusaDoPedidoEhRecusaTecnicaComOuSemAssinatura(int codigo) {
        ResultadoConsulta esperado = consultaComFalha(RECUSA_TECNICA, "HTTP " + codigo);

        assertThat(consultar(RespostaDeTeste.semCorpo(codigo))).isEqualTo(esperado);
        assertThat(consultar(RespostaDeTeste.semCorpo(codigo).semAssinatura())).isEqualTo(esperado);
    }

    @ParameterizedTest
    @ValueSource(ints = {201, 202, 302, 405, 418, 422})
    void codigoForaDoContratoEhRespostaInesperada(int codigo) {
        String confirmacao = "{\"status\":\"CONFIRMADA\"}";

        assertThat(consultar(RespostaDeTeste.com(codigo, confirmacao)))
                .isEqualTo(consultaComFalha(RESPOSTA_INESPERADA, "HTTP " + codigo));
    }

    @Test
    void respostaGrandeDemaisEhRespostaInesperada() {
        String enorme = " ".repeat(ClienteCentral.LIMITE_DO_CORPO + 1);

        assertThat(consultar(RespostaDeTeste.com(200, enorme)))
                .isEqualTo(consultaComFalha(RESPOSTA_INESPERADA, "resposta grande demais"));
    }

    @Test
    void registroDevolveAFalha() {
        assertThat(registrar(RespostaDeTeste.semCorpo(503)))
                .isEqualTo(new ResultadoRegistro.Falha(INDISPONIBILIDADE, "HTTP 503"));
        assertThat(registrar(RespostaDeTeste.semCorpo(409)))
                .isEqualTo(new ResultadoRegistro.Falha(RECUSA_TECNICA, "HTTP 409"));
    }

    @Test
    void autorizacaoLancaAFalha() {
        FalhaCentralException falha = catchThrowableOfType(
                FalhaCentralException.class, () -> autorizar(RespostaDeTeste.semCorpo(503)));

        assertThat(falha.tipo()).isEqualTo(INDISPONIBILIDADE);
        assertThat(falha.detalhe()).isEqualTo("HTTP 503");
    }

    @Test
    void agendaLancaAFalha() {
        central.responder(RespostaDeTeste.semCorpo(401));

        FalhaCentralException falha = catchThrowableOfType(
                FalhaCentralException.class, () -> central.cliente().consultarAgenda("BENEF-001"));

        assertThat(falha.tipo()).isEqualTo(RECUSA_TECNICA);
    }

    @Test
    void falhaNaoRevelaDadosDaRequisicaoNemDaResposta() {
        String corpoComConta = "{\"erro\":\"conta 98765-4\"}";

        assertThat(registrar(RespostaDeTeste.com(503, corpoComConta)).toString())
                .doesNotContain("98765-4", CHAVE.toString());
        assertThat(registrar(RespostaDeTeste.com(202, corpoComConta)).toString())
                .doesNotContain("98765-4", CHAVE.toString());
        assertThat(registrar(RespostaDeTeste.com(202, "conta 98765-4")).toString())
                .doesNotContain("98765-4", CHAVE.toString());
    }

    @Test
    void mensagemDaExcecaoNaoTrazCorpoNemCausa() {
        FalhaCentralException falha = catchThrowableOfType(
                FalhaCentralException.class, () -> autorizar(RespostaDeTeste.com(201, "conta 98765-4")));

        assertThat(falha).hasMessage("Falha na Central: RESPOSTA_INESPERADA (corpo ilegível)").hasNoCause();
    }

    private CentralConvenios clienteCujaConexaoFalhaCom(IOException erro) {
        return central.clienteComConexao((endereco, metodo) -> {
            throw erro;
        });
    }

    private static ResultadoConsulta consultaComFalha(TipoFalha tipo, String detalhe) {
        return new ResultadoConsulta.Falha(tipo, detalhe);
    }
}
