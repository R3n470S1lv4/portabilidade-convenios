package br.com.portabilidade.infra.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.portabilidade.aplicacao.porta.FalhaCentralException;
import br.com.portabilidade.dominio.operacao.TipoFalha;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class OperacaoApiTest extends TesteDeOperacoes {

    private static final String CORPO_DA_OPERACAO_CRIADA = """
            {"id": "%s", "beneficiarioId": "BENEF-001", "status": "PENDENTE", "protocolo": null,
             "motivoRejeicao": null, "criadaEm": "2030-01-10T02:30:00Z", "valorTotal": 300.30,
             "parcelas": [
               {"parcelaId": "P01", "convenioId": "CONV-A", "valor": 100.10, "dataDesconto": "2030-02-05"},
               {"parcelaId": "P02", "convenioId": "CONV-A", "valor": 200.20, "dataDesconto": "2030-03-05"}],
             "contaRecebimento": {"banco": "001", "agencia": "0001", "contaMascarada": "****-4",
               "situacao": "SOLICITADA"},
             "acompanhamento": {"situacao": "AUTOMATICO", "ultimaTentativaEm": null},
             "eventos": [{"ocorridoEm": "2030-01-10T02:30:00Z", "tipo": "OPERACAO_SOLICITADA", "tipoFalha": null,
               "statusAnterior": null, "statusNovo": "PENDENTE", "detalhe": null}]}
            """;

    @Test
    void operacaoNovaDevolve201ComOEnderecoEFicaGravada() {
        MvcTestResult resposta = criarOperacao(CHAVE, pedidoDe("P02", "P01"));

        assertThat(resposta).hasStatus(201).bodyJson()
                .isStrictlyEqualTo(CORPO_DA_OPERACAO_CRIADA.formatted(obterId(resposta)));
        assertThat(resposta).headers().hasValue("Location", "/api/operacoes/" + obterId(resposta));
        assertThat(banco.contarOperacoes()).isEqualTo(1);
        assertThat(banco.contarReservas()).isEqualTo(2);
        assertThat(banco.contarEventos()).isEqualTo(1);
    }

    @Test
    void criarAindaNaoEnviaAOperacaoParaACentral() {
        criarOperacao(CHAVE, pedidoDe("P01"));

        verify(central, never()).registrar(any());
    }

    @Test
    void pedidoRepetidoDevolve200ComAMesmaSemChamarACentralDeNovo() {
        String id = obterId(criarOperacao(CHAVE, pedidoDe("P01", "P02")));

        MvcTestResult repetida = criarOperacao(CHAVE, pedidoDe("P02", "P01"));

        assertThat(repetida).hasStatus(200).bodyJson().isStrictlyEqualTo(CORPO_DA_OPERACAO_CRIADA.formatted(id));
        assertThat(repetida).headers().doesNotContainHeader("Location");
        assertThat(banco.contarOperacoes()).isEqualTo(1);
        verify(central, times(1)).consultarAgenda(BENEFICIARIO);
    }

    @Test
    void chaveEmMaiusculasEhAMesmaChave() {
        criarOperacao(CHAVE, pedidoDe("P01"));

        assertThat(criarOperacao(CHAVE.toUpperCase(), pedidoDe("P01"))).hasStatus(200);
    }

    @Test
    void mesmaChaveComOutroConteudoDevolve409EPreservaAOriginal() {
        String id = obterId(criarOperacao(CHAVE, pedidoDe("P01")));

        assertRecusada(criarOperacao(CHAVE, pedidoDe("P02")), 409, "CHAVE_IDEMPOTENCIA_CONFLITO");
        assertRecusada(criarOperacao(CHAVE, pedidoComConta(OUTRA_CONTA, "P01")), 409, "CHAVE_IDEMPOTENCIA_CONFLITO");

        assertThat(obterId(criarOperacao(CHAVE, pedidoDe("P01")))).isEqualTo(id);
        assertThat(banco.contarOperacoes()).isEqualTo(1);
        assertThat(banco.contarReservas()).isEqualTo(1);
    }

    @Test
    void espacosDasPontasDosIdsSaoRemovidos() {
        String pedido = """
                {"beneficiarioId": " BENEF-001 ", "parcelaIds": [" P01", "P02 "],
                 "contaRecebimento": {"banco": "001", "agencia": "0001", "conta": "12345-6"}}
                """;

        assertCriada(criarOperacao(CHAVE, pedido));
    }

    @Test
    void parcelaRepetidaSoPelosEspacosEhRecusada() {
        assertCamposInvalidos(criarOperacao(CHAVE, pedidoDe("P01", " P01")), "parcelaIds");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "1-1-1-1-1", "00000000-0000-0000-0000-00000000000g"})
    void chaveQueNaoEhUuidEhRecusada(String chave) {
        assertCamposInvalidos(criarOperacao(chave, pedidoDe("P01")), "Idempotency-Key");
    }

    @Test
    void chaveAusenteEhRecusada() {
        assertCamposInvalidos(criarOperacaoSemChave(pedidoDe("P01")), "Idempotency-Key");
    }

    @Test
    void chaveECorpoInvalidosSaoInformadosJuntos() {
        assertCamposInvalidos(criarOperacao("abc", "{}"),
                "Idempotency-Key", "beneficiarioId", "contaRecebimento", "parcelaIds");
    }

    static List<String[]> corposInvalidos() {
        return List.of(
                new String[] {"beneficiarioId", corpo("\"A/B\"", "[\"P01\"]", "\"001\"", "\"1\"", "\"1\"")},
                new String[] {"beneficiarioId", corpo("null", "[\"P01\"]", "\"001\"", "\"1\"", "\"1\"")},
                new String[] {"parcelaIds", corpo("\"B\"", "[]", "\"001\"", "\"1\"", "\"1\"")},
                new String[] {"parcelaIds", corpo("\"B\"", "null", "\"001\"", "\"1\"", "\"1\"")},
                new String[] {"parcelaIds", corpo("\"B\"", "[\"P01\", \"P01\"]", "\"001\"", "\"1\"", "\"1\"")},
                new String[] {"parcelaIds[1]", corpo("\"B\"", "[\"P01\", \"P 2\"]", "\"001\"", "\"1\"", "\"1\"")},
                new String[] {"parcelaIds[0]", corpo("\"B\"", "[null]", "\"001\"", "\"1\"", "\"1\"")},
                new String[] {"contaRecebimento.banco", corpo("\"B\"", "[\"P01\"]", "\"abc\"", "\"1\"", "\"1\"")},
                new String[] {"contaRecebimento.agencia", corpo("\"B\"", "[\"P01\"]", "\"001\"", "\"\"", "\"1\"")},
                new String[] {"contaRecebimento.conta", corpo("\"B\"", "[\"P01\"]", "\"001\"", "\"1\"", "null")},
                new String[] {"contaRecebimento.conta",
                    corpo("\"B\"", "[\"P01\"]", "\"001\"", "\"1\"", "\"123456789012345678901\"")});
    }

    @ParameterizedTest
    @MethodSource("corposInvalidos")
    void corpoInvalidoEhRecusadoSemChamarACentral(String campo, String corpo) {
        assertCamposInvalidos(criarOperacao(CHAVE, corpo), campo);
        verifyNoInteractions(central);
    }

    @Test
    void semAutorizacaoDevolve403() {
        banco.limpar();

        assertRecusada(criarOperacao(CHAVE, pedidoDe("P01")), 403, "SEM_AUTORIZACAO");
        assertNadaGravado();
    }

    @Test
    void umaParcelaInelegivelRecusaTodasEInformaCadaMotivo() {
        banco.reservar(BENEFICIARIO, "P03");
        when(central.consultarAgenda(BENEFICIARIO)).thenReturn(List.of(
                AGENDA.get(0),
                AGENDA.get(2),
                parcela("LIQUIDADA", "CONV-A", "1.00", "2030-02-05", "LIQUIDADA"),
                parcela("DE-HOJE", "CONV-A", "1.00", "2030-01-09", "ABERTA"),
                parcela("SEM-OPT-IN", "CONV-B", "1.00", "2030-02-05", "ABERTA")));

        MvcTestResult resposta = criarOperacao(CHAVE,
                pedidoDe("P01", "LIQUIDADA", "DE-HOJE", "SEM-OPT-IN", "INEXISTENTE", "P03"));

        assertInelegiveis(resposta, List.of(
                inelegivel("LIQUIDADA", "STATUS_NAO_ABERTA"),
                inelegivel("DE-HOJE", "DATA_NAO_FUTURA"),
                inelegivel("SEM-OPT-IN", "NAO_ENCONTRADA"),
                inelegivel("INEXISTENTE", "NAO_ENCONTRADA"),
                inelegivel("P03", "EM_OPERACAO")));
        assertThat(banco.contarOperacoes()).isZero();
        assertThat(banco.contarEventos()).isZero();
        assertThat(banco.contarReservas()).isEqualTo(1);
    }

    @Test
    void parcelaDeOutraOperacaoEhRecusada() {
        criarOperacao(CHAVE, pedidoDe("P01"));

        assertInelegiveis(criarOperacao(OUTRA_CHAVE, pedidoDe("P01", "P02")),
                List.of(inelegivel("P01", "EM_OPERACAO")));
        assertThat(banco.contarOperacoes()).isEqualTo(1);
    }

    // Não há como saber qual dos valores é o certo.
    @Test
    void parcelaPedidaQueVemDuplicadaNaAgendaEhFalhaDaCentral() {
        when(central.consultarAgenda(BENEFICIARIO)).thenReturn(List.of(
                AGENDA.get(0), parcela("P01", "CONV-A", "999.99", "2030-02-05", "ABERTA"), AGENDA.get(1)));

        assertRecusada(criarOperacao(CHAVE, pedidoDe("P01")), 502, "CENTRAL_RESPOSTA_INESPERADA");
        assertNadaGravado();
        assertCriada(criarOperacao(CHAVE, pedidoDe("P02")));
    }

    @ParameterizedTest
    @EnumSource(TipoFalha.class)
    void falhaDaCentralNaoGravaNadaEAMesmaChavePodeSerReenviada(TipoFalha tipo) {
        when(central.consultarAgenda(BENEFICIARIO))
                .thenThrow(new FalhaCentralException(tipo, "falha de teste"))
                .thenReturn(AGENDA);

        assertThat(criarOperacao(CHAVE, pedidoDe("P01"))).hasStatus5xxServerError();
        assertNadaGravado();
        assertCriada(criarOperacao(CHAVE, pedidoDe("P01")));
    }

    @ParameterizedTest
    @CsvSource({"P01, 100.10", "P02, 200.20"})
    void oValorVemDaAgendaENaoDaTela(String parcelaId, double valorDaAgenda) {
        String pedidoAdulterado = pedidoDe(parcelaId).replace("\"parcelaIds\"", "\"valorTotal\": 1, \"parcelaIds\"");

        assertThat(criarOperacao(UUID.randomUUID().toString(), pedidoAdulterado)).hasStatus(201).bodyJson()
                .extractingPath("$.valorTotal").isEqualTo(valorDaAgenda);
    }

    private void assertCamposInvalidos(MvcTestResult resposta, String... campos) {
        assertRecusada(resposta, 400, "VALIDACAO");
        assertThat(resposta).bodyJson().extractingPath("$.campos[*].campo").isEqualTo(List.of(campos));
        assertNadaGravado();
    }

    private static String corpo(String beneficiarioId, String parcelaIds, String numeroDoBanco, String agencia,
            String conta) {
        return """
                {"beneficiarioId": %s, "parcelaIds": %s,
                 "contaRecebimento": {"banco": %s, "agencia": %s, "conta": %s}}
                """.formatted(beneficiarioId, parcelaIds, numeroDoBanco, agencia, conta);
    }
}
