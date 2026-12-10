package br.com.portabilidade.infra.central;

import static br.com.portabilidade.dominio.operacao.TipoFalha.RESPOSTA_INESPERADA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.junit.jupiter.api.Assertions.assertTimeout;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import br.com.portabilidade.aplicacao.porta.CentralConvenios;
import br.com.portabilidade.aplicacao.porta.FalhaCentralException;
import br.com.portabilidade.aplicacao.porta.ResultadoConsulta;
import br.com.portabilidade.aplicacao.porta.ResultadoConsulta.Confirmada;
import br.com.portabilidade.aplicacao.porta.ResultadoConsulta.Pendente;
import br.com.portabilidade.aplicacao.porta.ResultadoConsulta.Rejeitada;
import br.com.portabilidade.aplicacao.porta.ResultadoRegistro;
import br.com.portabilidade.aplicacao.porta.ResultadoRegistro.Aceito;
import br.com.portabilidade.aplicacao.porta.ResultadoRegistro.Recusado;
import br.com.portabilidade.dominio.agenda.Parcela;
import br.com.portabilidade.dominio.operacao.MotivoRejeicao;
import br.com.portabilidade.infra.central.MensagensCentral.ParcelaRecebida;
import java.math.BigDecimal;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

/** Respostas assinadas: sucesso conforme o contrato e corpos fora dele (CA-06.5). */
class CentralConveniosHttpTest extends TesteDaCentral {

    private static final String PARCELA = """
            {"parcelaId": "P01", "convenioId": "CONV-A", "valor": 150.5,
             "dataDesconto": "2030-01-10", "status": "ABERTA"}""";

    // --- autorizar

    @ParameterizedTest
    @ValueSource(ints = {200, 201})
    void autorizacaoNovaOuExistenteDevolveOIdentificador(int codigo) {
        assertThat(autorizar(RespostaDeTeste.com(codigo, "{\"autorizacaoId\":\"AUT-1\"}"))).isEqualTo("AUT-1");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{", "null", "[]", "{}", "{\"autorizacaoId\":null}", "{\"autorizacaoId\":\" \"}"})
    void autorizacaoSemIdentificadorEhRespostaInesperada(String corpo) {
        FalhaCentralException falha = catchThrowableOfType(
                FalhaCentralException.class, () -> autorizar(RespostaDeTeste.com(201, corpo)));

        assertThat(falha.tipo()).isEqualTo(RESPOSTA_INESPERADA);
    }

    @Test
    void identificadorDaAutorizacaoTemNoMaximo255Caracteres() {
        String noLimite = "A".repeat(255);
        RespostaDeTeste acimaDoLimite = autorizacaoComId("A".repeat(256));

        assertThat(autorizar(autorizacaoComId(noLimite))).isEqualTo(noLimite);
        FalhaCentralException falha = catchThrowableOfType(
                FalhaCentralException.class, () -> autorizar(acimaDoLimite));
        assertThat(falha).isNotNull();
        assertThat(falha.tipo()).isEqualTo(RESPOSTA_INESPERADA);
    }

    // --- consultarAgenda

    @Test
    void agendaDevolveAsParcelas() {
        List<Parcela> agenda = agenda("[" + PARCELA + "]");

        assertThat(agenda).containsExactly(new Parcela(
                "P01", "CONV-A", new BigDecimal("150.50"), LocalDate.of(2030, 1, 10), "ABERTA"));
    }

    @Test
    void agendaVaziaNaoEhFalha() {
        assertThat(agenda("[]")).isEmpty();
    }

    @Test
    void agendaIgnoraCampoDesconhecido() {
        String comCampoNovo = PARCELA.replace("{", "{\"campoNovo\": 1, ");

        assertThat(agenda("[" + comCampoNovo + "]")).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "", "{", "null", "{}", "[null]", "[{}]",
        "[{\"convenioId\":\"CONV-A\",\"valor\":1,\"dataDesconto\":\"2030-01-10\",\"status\":\"ABERTA\"}]",
        "[{\"parcelaId\":\"P01\",\"valor\":1,\"dataDesconto\":\"2030-01-10\",\"status\":\"ABERTA\"}]",
        "[{\"parcelaId\":\"P01\",\"convenioId\":\"CONV-A\",\"dataDesconto\":\"2030-01-10\",\"status\":\"ABERTA\"}]",
        "[{\"parcelaId\":\"P01\",\"convenioId\":\"CONV-A\",\"valor\":1,\"status\":\"ABERTA\"}]",
        "[{\"parcelaId\":\"P01\",\"convenioId\":\"CONV-A\",\"valor\":1,\"dataDesconto\":\"2030-01-10\"}]",
        "[{\"parcelaId\":\"P01\",\"convenioId\":\"CONV-A\",\"valor\":1,\"dataDesconto\":\"10/01\",\"status\":\"ABERTA\"}]"
    })
    void agendaIlegivelOuComParcelaInvalidaEhRespostaInesperada(String corpo) {
        assertAgendaInesperada(corpo);
    }

    @Test
    void umaParcelaInvalidaTornaAAgendaInteiraInvalida() {
        FalhaCentralException falha = catchThrowableOfType(
                FalhaCentralException.class, () -> agenda("[" + PARCELA + ", {}]"));

        assertThat(falha.tipo()).isEqualTo(RESPOSTA_INESPERADA);
        assertThat(falha.detalhe()).isEqualTo("parcela inválida");
    }

    @Test
    void umParcelaIdForaDoFormatoTornaAAgendaInteiraInvalida() {
        String comBarraNoId = PARCELA.replace("P01", "P/01");

        assertAgendaInesperada("[" + PARCELA + ", " + comBarraNoId + "]");
    }

    @Test
    void agendaComParcelaLiquidadaZeradaDevolveTodas() {
        String liquidada = parcela("0", "LIQUIDADA");

        assertThat(agenda("[" + PARCELA + ", " + liquidada + ", " + PARCELA + "]")).hasSize(3);
    }

    @ParameterizedTest
    @CsvSource({"0, ABERTA", "-0.01, ABERTA", "-0.01, LIQUIDADA", "150.505, ABERTA", "10000000000000, ABERTA"})
    void agendaComValorForaDaRegraEhRespostaInesperada(String valor, String status) {
        assertAgendaInesperada("[" + PARCELA + ", " + parcela(valor, status) + "]");
    }

    @ParameterizedTest
    @ValueSource(strings = {"1e50000000", "1e-50000000"})
    void agendaComExpoenteExcessivoEhRecusadaRapidamente(String valor) {
        String agenda = "[" + parcela(valor, "ABERTA") + "]";

        assertTimeout(Duration.ofSeconds(5), () -> assertAgendaInesperada(agenda));
    }

    @Test
    void defeitoNossoAoConverterAParcelaNaoViraRespostaInesperada() {
        IllegalArgumentException defeito = new IllegalArgumentException("defeito de teste");
        ParcelaRecebida parcelaComDefeito = mock(ParcelaRecebida.class);
        when(parcelaComDefeito.paraDominio()).thenThrow(defeito);

        CentralConvenios cliente = clienteQueRecebe(parcelaComDefeito);

        assertThatThrownBy(() -> cliente.consultarAgenda("BENEF-001")).isSameAs(defeito);
    }

    @ParameterizedTest
    @ValueSource(strings = {".", ".."})
    void identificadorQueMudariaOCaminhoNaoEhEnviado(String identificador) {
        assertThatExceptionOfType(IdentificadorInvalidoException.class)
                .isThrownBy(() -> central.cliente().consultarAgenda(identificador));
        assertThatExceptionOfType(IdentificadorInvalidoException.class)
                .isThrownBy(() -> central.cliente().consultar(identificador));

        assertThat(central.recebidas()).isEmpty();
    }

    // --- registrar

    @Test
    void registroAceitoDevolveOProtocolo() {
        assertThat(registrar(RespostaDeTeste.com(202, "{\"protocolo\":\"PROT-1\"}"))).isEqualTo(new Aceito("PROT-1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{", "null", "{}", "{\"protocolo\":null}", "{\"protocolo\":\"\"}",
        "{\"protocolo\":\".\"}", "{\"protocolo\":\"..\"}"})
    void registroSemProtocoloValidoEhRespostaInesperada(String corpo) {
        ResultadoRegistro resultado = registrar(RespostaDeTeste.com(202, corpo));

        assertThat(resultado).isInstanceOfSatisfying(ResultadoRegistro.Falha.class,
                falha -> assertThat(falha.tipo()).isEqualTo(RESPOSTA_INESPERADA));
    }

    @Test
    void protocoloTemNoMaximo255Caracteres() {
        String noLimite = "P".repeat(255);
        String acimaDoLimite = "P".repeat(256);

        assertThat(registrar(aceiteComProtocolo(noLimite))).isEqualTo(new Aceito(noLimite));
        assertThat(registrar(aceiteComProtocolo(acimaDoLimite)))
                .isEqualTo(new ResultadoRegistro.Falha(RESPOSTA_INESPERADA, "protocolo longo demais"));
    }

    @Test
    void recusaDeNegocioDevolveOMotivo() {
        assertThat(registrar(RespostaDeTeste.com(422, "{\"motivo\":\"Parcela já liquidada\"}")))
                .isEqualTo(new Recusado(MotivoRejeicao.informado("Parcela já liquidada")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{}", "{\"motivo\":null}", "{\"motivo\":\"  \"}"})
    void recusaDeNegocioSemMotivoContinuaSendoRecusa(String corpo) {
        assertThat(registrar(RespostaDeTeste.com(422, corpo)))
                .isEqualTo(new Recusado(MotivoRejeicao.naoInformado()));
    }

    @Test
    void recusaDeNegocioIlegivelNaoDecideAOperacao() {
        assertThat(registrar(RespostaDeTeste.com(422, "{")))
                .isEqualTo(new ResultadoRegistro.Falha(RESPOSTA_INESPERADA, "corpo ilegível"));
    }

    // --- consultar

    @Test
    void consultaConfirmada() {
        assertThat(consultar(RespostaDeTeste.com(200, "{\"status\":\"CONFIRMADA\",\"motivoRejeicao\":null}")))
                .isEqualTo(new Confirmada());
    }

    @Test
    void consultaRejeitadaDevolveOMotivo() {
        assertThat(consultar(RespostaDeTeste.com(200, "{\"status\":\"REJEITADA\",\"motivoRejeicao\":\"Sem margem\"}")))
                .isEqualTo(new Rejeitada(MotivoRejeicao.informado("Sem margem")));
    }

    @Test
    void consultaRejeitadaSemMotivo() {
        assertThat(consultar(RespostaDeTeste.com(200, "{\"status\":\"REJEITADA\"}")))
                .isEqualTo(new Rejeitada(MotivoRejeicao.naoInformado()));
    }

    @Test
    void consultaPendente() {
        assertThat(consultar(RespostaDeTeste.com(200, "{\"status\":\"PENDENTE\"}"))).isEqualTo(Pendente.semEspera());
    }

    @Test
    void consulta204EhPendenteComAEsperaPedida() {
        assertThat(consultar(RespostaDeTeste.semCorpo(204).comRetryAfter("7")))
                .isEqualTo(Pendente.comEspera(Duration.ofSeconds(7)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "1.5", "abc", "99999999999", "Wed, 21 Oct 2030 07:28:00 GMT"})
    void retryAfterInvalidoEhIgnorado(String invalido) {
        ResultadoConsulta resultado = consultar(RespostaDeTeste.semCorpo(204).comRetryAfter(invalido));

        assertThat(resultado).isInstanceOfSatisfying(Pendente.class,
                pendente -> assertThat(pendente.espera()).isZero());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "", "{", "null", "[]", "{}", "{\"status\":null}", "{\"status\":\"CANCELADA\"}", "{\"status\":\"confirmada\"}"
    })
    void consultaComCorpoForaDoContratoEhRespostaInesperada(String corpo) {
        ResultadoConsulta resultado = consultar(RespostaDeTeste.com(200, corpo));

        assertThat(resultado).isInstanceOfSatisfying(ResultadoConsulta.Falha.class,
                falha -> assertThat(falha.tipo()).isEqualTo(RESPOSTA_INESPERADA));
    }

    private static RespostaDeTeste aceiteComProtocolo(String protocolo) {
        return RespostaDeTeste.com(202, "{\"protocolo\":\"" + protocolo + "\"}");
    }

    private static RespostaDeTeste autorizacaoComId(String autorizacaoId) {
        return RespostaDeTeste.com(201, "{\"autorizacaoId\":\"" + autorizacaoId + "\"}");
    }

    private static String parcela(String valor, String status) {
        return """
                {"parcelaId": "P02", "convenioId": "CONV-A", "valor": %s,
                 "dataDesconto": "2030-01-10", "status": "%s"}""".formatted(valor, status);
    }

    private static CentralConvenios clienteQueRecebe(ParcelaRecebida parcela) {
        ClienteCentral http = mock(ClienteCentral.class);
        JsonMapper json = mock(JsonMapper.class);
        byte[] corpo = "[]".getBytes(StandardCharsets.UTF_8);
        when(http.enviar(any())).thenReturn(new RespostaCentral(200, "", corpo));
        when(json.readValue(corpo, ParcelaRecebida[].class)).thenReturn(new ParcelaRecebida[] {parcela});
        return new CentralConveniosHttp(http, URI.create("http://central.teste"), json);
    }

    private List<Parcela> agenda(String corpo) {
        central.responder(RespostaDeTeste.com(200, corpo));
        return central.cliente().consultarAgenda("BENEF-001");
    }

    private void assertAgendaInesperada(String corpo) {
        FalhaCentralException falha = catchThrowableOfType(FalhaCentralException.class, () -> agenda(corpo));

        assertThat(falha.tipo()).isEqualTo(RESPOSTA_INESPERADA);
    }
}
