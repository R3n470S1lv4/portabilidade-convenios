package br.com.portabilidade.infra.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.portabilidade.aplicacao.porta.FalhaCentralException;
import br.com.portabilidade.dominio.agenda.Parcela;
import br.com.portabilidade.dominio.operacao.TipoFalha;
import com.jayway.jsonpath.JsonPath;
import java.io.UnsupportedEncodingException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class AgendaApiTest extends TesteDaApi {

    private static final LocalDate HOJE_EM_BRASILIA = LocalDate.of(2030, 1, 9);
    private static final LocalDate AMANHA = HOJE_EM_BRASILIA.plusDays(1);

    @Test
    void parcelaElegivelVemCompletaESemMotivo() throws Exception {
        banco.autorizar("BENEF-001", "CONV-A");
        centralTemAgenda(aberta("P01", "CONV-A", AMANHA));

        MvcTestResult resposta = consultarAgenda("BENEF-001");

        assertThat(resposta).hasStatus(200).bodyJson().isStrictlyEqualTo("""
                {"beneficiarioId": "BENEF-001", "parcelas": [
                  {"parcelaId": "P01", "convenioId": "CONV-A", "valor": 150.50, "dataDesconto": "2030-01-10",
                   "status": "ABERTA", "elegivel": true, "motivoInelegibilidade": null}]}
                """);
        // A comparação de JSON ignora zeros à direita; o contrato pede duas casas.
        assertThat(resposta.getResponse().getContentAsString()).contains("\"valor\":150.50");
    }

    @Test
    void parcelaInelegivelInformaOMotivo() {
        banco.autorizar("BENEF-001", "CONV-A");
        banco.reservar("BENEF-001", "P03");
        centralTemAgenda(
                parcela("P01", "CONV-A", "0", AMANHA, "LIQUIDADA"),
                aberta("P02", "CONV-A", HOJE_EM_BRASILIA),
                aberta("P03", "CONV-A", AMANHA));

        assertThat(consultarAgenda("BENEF-001")).hasStatus(200).bodyJson()
                .isLenientlyEqualTo("""
                        {"parcelas": [
                          {"parcelaId": "P01", "valor": 0, "elegivel": false,
                           "motivoInelegibilidade": "STATUS_NAO_ABERTA"},
                          {"parcelaId": "P02", "elegivel": false, "motivoInelegibilidade": "DATA_NAO_FUTURA"},
                          {"parcelaId": "P03", "elegivel": false, "motivoInelegibilidade": "EM_OPERACAO"}]}
                        """);
    }

    @Test
    void reservaDeOutroBeneficiarioNaoInterfere() {
        banco.autorizar("BENEF-001", "CONV-A");
        banco.reservar("BENEF-002", "P01");
        centralTemAgenda(aberta("P01", "CONV-A", AMANHA));

        assertThat(consultarAgenda("BENEF-001")).bodyJson().extractingPath("$.parcelas[0].elegivel").isEqualTo(true);
    }

    @Test
    void semNenhumaAutorizacaoDevolve403SemChamarACentral() {
        banco.autorizar("BENEF-002", "CONV-A");

        MvcTestResult resposta = consultarAgenda("BENEF-001");

        assertThat(resposta).hasStatus(403).bodyJson().extractingPath("$.codigo").isEqualTo("SEM_AUTORIZACAO");
        verifyNoInteractions(central);
    }

    @Test
    void parcelasDeConvenioNaoAutorizadoSaoDescartadasSemAviso() throws Exception {
        banco.autorizar("BENEF-001", "CONV-A");
        centralTemAgenda(aberta("P01", "CONV-A", AMANHA), aberta("P02", "CONV-B", AMANHA));

        MvcTestResult resposta = consultarAgenda("BENEF-001");

        assertThat(idsDasParcelas(resposta)).containsExactly("P01");
        assertThat(resposta.getResponse().getContentAsString()).doesNotContain("CONV-B", "P02");
    }

    @Test
    void segundoConvenioAutorizadoPassaAAparecer() {
        banco.autorizar("BENEF-001", "CONV-A");
        centralTemAgenda(aberta("P01", "CONV-A", AMANHA), aberta("P02", "CONV-B", AMANHA));
        when(central.autorizar("BENEF-001", "CONV-B")).thenReturn("AUT-2");

        registrarAutorizacao("BENEF-001", "CONV-B");

        assertThat(idsDasParcelas(consultarAgenda("BENEF-001"))).containsExactly("P01", "P02");
    }

    @Test
    void soParcelasDeConveniosNaoAutorizadosDevolveListaVazia() {
        banco.autorizar("BENEF-001", "CONV-A");
        centralTemAgenda(aberta("P01", "CONV-B", AMANHA));

        assertThat(consultarAgenda("BENEF-001")).hasStatus(200).bodyJson()
                .isStrictlyEqualTo("{\"beneficiarioId\": \"BENEF-001\", \"parcelas\": []}");
    }

    @Test
    void agendaVaziaDevolveListaVazia() {
        banco.autorizar("BENEF-001", "CONV-A");
        centralTemAgenda();

        assertThat(consultarAgenda("BENEF-001")).hasStatus(200).bodyJson()
                .isStrictlyEqualTo("{\"beneficiarioId\": \"BENEF-001\", \"parcelas\": []}");
    }

    @Test
    void parcelasVemOrdenadasPorData() {
        banco.autorizar("BENEF-001", "CONV-A");
        banco.autorizar("BENEF-001", "CONV-B");
        centralTemAgenda(
                aberta("P03", "CONV-A", AMANHA.plusMonths(2)),
                aberta("P01", "CONV-B", AMANHA),
                aberta("P02", "CONV-A", AMANHA.plusMonths(1)));

        assertThat(idsDasParcelas(consultarAgenda("BENEF-001"))).containsExactly("P01", "P02", "P03");
    }

    @ParameterizedTest
    @EnumSource(TipoFalha.class)
    void falhaDaCentralNuncaViraListaVazia(TipoFalha tipo) {
        banco.autorizar("BENEF-001", "CONV-A");
        when(central.consultarAgenda(any())).thenThrow(new FalhaCentralException(tipo, "falha de teste"));

        MvcTestResult resposta = consultarAgenda("BENEF-001");

        assertThat(resposta).hasStatus5xxServerError().bodyJson().doesNotHavePath("$.parcelas");
    }

    @Test
    void espacosDasPontasDoBeneficiarioSaoRemovidos() {
        banco.autorizar("BENEF-001", "CONV-A");
        centralTemAgenda(aberta("P01", "CONV-A", AMANHA));

        assertThat(idsDasParcelas(consultarAgenda(" BENEF-001 "))).containsExactly("P01");
    }

    @ParameterizedTest
    @ValueSource(strings = {" ", "A B", "A.B", "ação", "BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB"})
    void beneficiarioInvalidoDevolve400SemChamarACentral(String invalido) {
        MvcTestResult resposta = consultarAgenda(invalido);

        assertThat(resposta).hasStatus(400).bodyJson()
                .extractingPath("$.campos[*].campo").isEqualTo(List.of("beneficiarioId"));
        verifyNoInteractions(central);
    }

    private void centralTemAgenda(Parcela... parcelas) {
        when(central.consultarAgenda("BENEF-001")).thenReturn(List.of(parcelas));
    }

    private static Parcela aberta(String parcelaId, String convenioId, LocalDate dataDesconto) {
        return parcela(parcelaId, convenioId, "150.50", dataDesconto, "ABERTA");
    }

    private static Parcela parcela(
            String parcelaId, String convenioId, String valor, LocalDate dataDesconto, String status) {
        return new Parcela(parcelaId, convenioId, new BigDecimal(valor), dataDesconto, status);
    }

    private static List<String> idsDasParcelas(MvcTestResult resposta) {
        return JsonPath.read(corpo(resposta), "$.parcelas[*].parcelaId");
    }

    private static String corpo(MvcTestResult resposta) {
        try {
            return resposta.getResponse().getContentAsString();
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }
}
