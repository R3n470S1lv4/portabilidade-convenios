package br.com.centralsimulada.operacao;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.centralsimulada.ClienteDaCentral.Resposta;
import br.com.centralsimulada.TesteDeApi;
import java.time.Duration;
import java.util.UUID;

/** Passos comuns aos testes dos cenários de operações. */
abstract class TesteDeCenario extends TesteDeApi {

    static final Duration ATRASO_DA_DECISAO = Duration.ofSeconds(8);
    static final Duration ATRASO_DA_RESPOSTA = Duration.ofSeconds(8);

    private static final String CAMINHO = "/operacoes-portabilidade";

    static String novaChave() {
        return UUID.randomUUID().toString();
    }

    Resposta registrar(String chave, String beneficiario) {
        return registrarParcela(chave, beneficiario, "P01");
    }

    Resposta registrarParcela(String chave, String beneficiario, String parcela) {
        return central.postComChave(CAMINHO, chave, corpo(beneficiario, parcela));
    }

    /** Registra uma nova operação e devolve o protocolo. */
    String registrarNova(String beneficiario) {
        Resposta registro = registrar(novaChave(), beneficiario);
        assertThat(registro.codigo()).isEqualTo(202);
        return protocolo(registro);
    }

    Resposta consultar(String protocolo) {
        return central.get(CAMINHO + "/" + protocolo);
    }

    static String protocolo(Resposta registro) {
        return registro.json().get("protocolo").asString();
    }

    static void assertIndisponivel(Resposta resposta) {
        assertThat(resposta.codigo()).isEqualTo(503);
        assertThat(resposta.corpo()).isEmpty();
    }

    void assertPendente(String protocolo) {
        // A primeira consulta pendente responde 200 e as seguintes, 204.
        assertThat(consultar(protocolo).corpo()).isIn("", "{\"status\":\"PENDENTE\",\"motivoRejeicao\":null}");
    }

    void assertConfirmada(String protocolo) {
        assertThat(consultar(protocolo).corpo()).isEqualTo("{\"status\":\"CONFIRMADA\",\"motivoRejeicao\":null}");
    }

    void assertRejeitadaPorMargem(String protocolo) {
        assertThat(consultar(protocolo).corpo()).isEqualTo(
                "{\"status\":\"REJEITADA\",\"motivoRejeicao\":\"Margem consignável insuficiente\"}");
    }

    private static String corpo(String beneficiario, String parcela) {
        return """
                {"beneficiarioId":"%s","parcelas":["%s-%s"],"credorCessionario":"CREDOR-TESTE",\
                "contaRecebimento":{"banco":"000","agencia":"0000","conta":"00000-0"}}"""
                .formatted(beneficiario, beneficiario, parcela);
    }
}
