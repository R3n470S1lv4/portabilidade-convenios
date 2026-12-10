package br.com.portabilidade.infra.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import br.com.portabilidade.dominio.agenda.Parcela;
import com.jayway.jsonpath.JsonPath;
import java.io.UnsupportedEncodingException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Base dos testes de criação: beneficiário autorizado no CONV-A, com três parcelas, e conta de teste. */
abstract class TesteDeOperacoes extends TesteDaApi {

    static final String BENEFICIARIO = "BENEF-001";
    static final String CHAVE = "00000000-0000-0000-0000-00000000000a";
    static final String OUTRA_CHAVE = "00000000-0000-0000-0000-00000000000b";
    static final String CONTA = "98765-4";
    static final String OUTRA_CONTA = "55555-0";

    static final List<Parcela> AGENDA = List.of(
            parcela("P01", "CONV-A", "100.10", "2030-02-05", "ABERTA"),
            parcela("P02", "CONV-A", "200.20", "2030-03-05", "ABERTA"),
            parcela("P03", "CONV-A", "300.30", "2030-04-05", "ABERTA"));

    @BeforeEach
    void prepararAgenda() {
        banco.autorizar(BENEFICIARIO, "CONV-A");
        when(central.consultarAgenda(BENEFICIARIO)).thenReturn(AGENDA);
    }

    static Parcela parcela(String parcelaId, String convenioId, String valor, String data, String status) {
        return new Parcela(parcelaId, convenioId, new BigDecimal(valor), LocalDate.parse(data), status);
    }

    static String pedidoDe(String... parcelaIds) {
        return pedidoComConta(CONTA, parcelaIds);
    }

    static String pedidoComConta(String conta, String... parcelaIds) {
        return """
                {"beneficiarioId": "BENEF-001", "parcelaIds": ["%s"],
                 "contaRecebimento": {"banco": "001", "agencia": "0001", "conta": "%s"}}
                """.formatted(String.join("\", \"", parcelaIds), conta);
    }

    void assertCriada(MvcTestResult resposta) {
        assertThat(resposta).hasStatus(201);
    }

    void assertRecusada(MvcTestResult resposta, int status, String codigo) {
        assertThat(resposta).hasStatus(status).bodyJson().extractingPath("$.codigo").isEqualTo(codigo);
    }

    void assertInelegiveis(MvcTestResult resposta, List<Map<String, String>> parcelasEMotivos) {
        assertRecusada(resposta, 422, "PARCELA_INELEGIVEL");
        assertThat(resposta).bodyJson().extractingPath("$.parcelas").isEqualTo(parcelasEMotivos);
    }

    static Map<String, String> inelegivel(String parcelaId, String motivo) {
        return Map.of("parcelaId", parcelaId, "motivo", motivo);
    }

    void assertNadaGravado() {
        assertThat(banco.contarOperacoes()).isZero();
        assertThat(banco.contarParcelasDeOperacoes()).isZero();
        assertThat(banco.contarReservas()).isZero();
        assertThat(banco.contarEventos()).isZero();
    }

    static String obterId(MvcTestResult resposta) {
        try {
            return JsonPath.read(resposta.getResponse().getContentAsString(), "$.id");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }
}
