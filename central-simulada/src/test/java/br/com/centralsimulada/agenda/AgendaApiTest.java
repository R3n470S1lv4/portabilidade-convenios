package br.com.centralsimulada.agenda;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.centralsimulada.ClienteDaCentral.Resposta;
import br.com.centralsimulada.TesteDeApi;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class AgendaApiTest extends TesteDeApi {

    @Test
    void listaAsParcelasDoBeneficiario() {
        Resposta resposta = central.get("/beneficiarios/BENEF-001/agenda");

        assertThat(resposta.codigo()).isEqualTo(200);
        assertThat(resposta.json()).hasSize(9);
        JsonNode parcela = resposta.json().get(0);
        assertThat(parcela.propertyNames())
                .containsExactlyInAnyOrder("parcelaId", "convenioId", "valor", "dataDesconto", "status");
        assertThat(parcela.get("parcelaId").asString()).isEqualTo("BENEF-001-P01");
        assertThat(parcela.get("convenioId").asString()).isEqualTo("CONV-A");
        assertThat(parcela.get("dataDesconto").asString()).isEqualTo("2026-04-05");
        assertThat(parcela.get("status").asString()).isEqualTo("ABERTA");
        assertThat(parcela.get("valor").isNumber()).isTrue();
        assertThat(resposta.corpo()).containsPattern("\"valor\":\\d+\\.\\d{2}[,}]");
    }

    @Test
    void agendaDeDesconhecidoEVazia() {
        Resposta resposta = central.get("/beneficiarios/DESCONHECIDO/agenda");

        assertThat(resposta.codigo()).isEqualTo(200);
        assertThat(resposta.corpo()).isEqualTo("[]");
    }

    @Test
    void beneficiarioSemParcelasTemAgendaVazia() {
        Resposta resposta = central.get("/beneficiarios/BENEF-SEM-PARCELAS/agenda");

        assertThat(resposta.codigo()).isEqualTo(200);
        assertThat(resposta.corpo()).isEqualTo("[]");
    }

    @Test
    void agendaForaRespondeSempre503() {
        for (int consulta = 1; consulta <= 3; consulta++) {
            Resposta resposta = central.get("/beneficiarios/BENEF-AGENDA-FORA/agenda");

            assertThat(resposta.codigo()).isEqualTo(503);
            assertThat(resposta.corpo()).isEmpty();
        }
    }
}
