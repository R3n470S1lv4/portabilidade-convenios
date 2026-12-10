package br.com.portabilidade.infra.central;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class RequisicaoAssinadaTest extends TesteDaCentral {

    private static final RespostaDeTeste ACEITO = RespostaDeTeste.com(202, "{\"protocolo\":\"PROT-1\"}");

    @Test
    void autorizacaoEnviaOCorpoDoContratoAssinado() {
        autorizar(RespostaDeTeste.com(201, "{\"autorizacaoId\":\"AUT-1\"}"));

        TrocaHttp recebida = central.ultimaRecebida();
        assertThat(recebida.metodo()).isEqualTo("POST");
        assertThat(recebida.caminho()).isEqualTo("/autorizacoes");
        assertThat(recebida.recebido("Content-Type")).isEqualTo("application/json");
        assertMesmoJson(recebida.corpo(), "{\"beneficiarioId\":\"BENEF-001\",\"convenioId\":\"CONV-A\"}");
        assertThat(recebida.recebidos("Idempotency-Key")).isEmpty();
        assertAssinaturaValida(recebida, "");
    }

    @Test
    void registroEnviaAChaveDeIdempotenciaEOCorpoDoContratoAssinados() {
        registrar(ACEITO);

        TrocaHttp recebida = central.ultimaRecebida();
        assertThat(recebida.metodo()).isEqualTo("POST");
        assertThat(recebida.caminho()).isEqualTo("/operacoes-portabilidade");
        assertThat(recebida.recebidos("Idempotency-Key")).containsExactly(CHAVE.toString());
        assertMesmoJson(recebida.corpo(), """
                {"beneficiarioId": "BENEF-001", "parcelas": ["P01", "P02"], "credorCessionario": "CREDORA-X",
                 "contaRecebimento": {"banco": "001", "agencia": "0042", "conta": "98765-4"}}""");
        assertAssinaturaValida(recebida, CHAVE.toString());
    }

    @Test
    void agendaEConsultaSaoEnviadasSemCorpoEAssinadas() {
        central.responder(RespostaDeTeste.com(200, "[]"));
        central.cliente().consultarAgenda("BENEF-001");
        consultar(RespostaDeTeste.semCorpo(204));

        TrocaHttp agenda = central.recebidas().get(0);
        TrocaHttp consulta = central.recebidas().get(1);
        assertThat(agenda.metodo()).isEqualTo("GET");
        assertThat(agenda.caminho()).isEqualTo("/beneficiarios/BENEF-001/agenda");
        assertThat(agenda.bytes()).isEmpty();
        assertAssinaturaValida(agenda, "");
        assertThat(consulta.metodo()).isEqualTo("GET");
        assertThat(consulta.caminho()).isEqualTo("/operacoes-portabilidade/PROT-1");
        assertAssinaturaValida(consulta, "");
    }

    @Test
    void identificadorNaoAlteraOCaminhoChamado() {
        central.responder(RespostaDeTeste.com(200, "[]"));

        central.cliente().consultarAgenda("a/b?c=ç");

        TrocaHttp recebida = central.ultimaRecebida();
        assertThat(recebida.caminho()).isEqualTo("/beneficiarios/a%2Fb%3Fc%3D%C3%A7/agenda");
        assertAssinaturaValida(recebida, "");
    }

    @Test
    void textoComAcentoContinuaConferindoComAAssinatura() {
        central.responder(RespostaDeTeste.com(201, "{\"autorizacaoId\":\"AUT-1\"}"));

        central.cliente().autorizar("JOSÉ", "CONVÊNIO");

        assertThat(central.ultimaRecebida().corpo()).contains("JOSÉ", "CONVÊNIO");
        assertAssinaturaValida(central.ultimaRecebida(), "");
    }

    @Test
    void cadaChamadaTemUmaCorrelacaoNova() {
        registrar(ACEITO);
        registrar(ACEITO);

        UUID primeira = UUID.fromString(central.recebidas().get(0).correlacao());
        UUID segunda = UUID.fromString(central.recebidas().get(1).correlacao());
        assertThat(primeira).isNotEqualTo(segunda);
    }

    private void assertAssinaturaValida(TrocaHttp recebida, String chaveIdempotencia) {
        String timestamp = recebida.recebido("X-Timestamp");
        String texto = TextoAssinado.daRequisicao(recebida.metodo(), recebida.caminho(), timestamp,
                recebida.correlacao(), chaveIdempotencia, recebida.bytes());

        assertThat(timestamp).isEqualTo(String.valueOf(CentralDeTeste.AGORA.getEpochSecond()));
        assertThat(recebida.recebidos("X-Assinatura")).containsExactly(central.assinador().assinar(texto));
    }

    private static void assertMesmoJson(String recebido, String esperado) {
        JsonMapper json = new JsonMapper();
        assertThat(json.readTree(recebido)).isEqualTo(json.readTree(esperado));
    }
}
