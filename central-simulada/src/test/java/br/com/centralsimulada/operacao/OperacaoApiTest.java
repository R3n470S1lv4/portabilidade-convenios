package br.com.centralsimulada.operacao;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.centralsimulada.ClienteDaCentral.Resposta;
import br.com.centralsimulada.TesteDeApi;
import java.net.http.HttpRequest;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class OperacaoApiTest extends TesteDeApi {

    private static final String CAMINHO = "/operacoes-portabilidade";
    private static final String CORPO = corpo("BENEF-001-P01");
    private static final String OUTRO_CORPO = corpo("BENEF-001-P02");

    private final String chave = UUID.randomUUID().toString();

    @Test
    void registraDeImediatoComDecisaoPendente() {
        Resposta registro = registrar(chave, CORPO);

        assertThat(registro.codigo()).isEqualTo(202);
        assertThat(registro.json().propertyNames()).containsExactly("protocolo");
        assertSituacao(consultar(protocolo(registro)), "PENDENTE");
    }

    @Test
    void consultasSeguintesEnquantoPendenteRespondem204() {
        String protocolo = protocolo(registrar(chave, CORPO));
        consultar(protocolo);

        for (int i = 0; i < 2; i++) {
            Resposta seguinte = consultar(protocolo);
            assertThat(seguinte.codigo()).isEqualTo(204);
            assertThat(seguinte.retryAfter()).isEqualTo("2");
            assertThat(seguinte.corpo()).isEmpty();
        }
    }

    @Test
    void decisaoSoApareceAposOAtraso() {
        String protocolo = protocolo(registrar(chave, CORPO));

        relogio.avancar(Duration.ofSeconds(8).minusMillis(1));
        assertSituacao(consultar(protocolo), "PENDENTE");

        relogio.avancar(Duration.ofMillis(1));
        assertSituacao(consultar(protocolo), "CONFIRMADA");
        assertSituacao(consultar(protocolo), "CONFIRMADA");
    }

    @Test
    void repetirORegistroNaoAdiaADecisao() {
        String protocolo = protocolo(registrar(chave, CORPO));
        relogio.avancar(Duration.ofSeconds(5));
        registrar(chave, CORPO);
        relogio.avancar(Duration.ofSeconds(3));

        assertSituacao(consultar(protocolo), "CONFIRMADA");
    }

    @Test
    void mesmaChaveEConteudoDevolvemOMesmoProtocolo() {
        Resposta primeiro = registrar(chave, CORPO);
        Resposta segundo = registrar(chave, CORPO);

        assertThat(segundo.codigo()).isEqualTo(202);
        assertThat(protocolo(segundo)).isNotBlank().isEqualTo(protocolo(primeiro));
    }

    @Test
    void chavesDiferentesGeramProtocolosDiferentes() {
        assertThat(protocolo(registrar(chave, CORPO)))
                .isNotEqualTo(protocolo(registrar(UUID.randomUUID().toString(), CORPO)));
    }

    @Test
    void registrosSimultaneosGeramUmSoProtocolo() {
        List<Resposta> respostas = Stream.generate(() -> central.postComChaveAssincrono(CAMINHO, chave, CORPO))
                .limit(20).toList().stream().map(CompletableFuture::join).toList();

        assertThat(respostas).extracting(Resposta::codigo).containsOnly(202);
        assertThat(respostas).extracting(OperacaoApiTest::protocolo).containsOnly(protocolo(respostas.get(0)));
    }

    @Test
    void mesmaChaveComConteudoDiferenteConflitaEPreservaOOriginal() {
        String protocolo = protocolo(registrar(chave, CORPO));

        assertThat(registrar(chave, OUTRO_CORPO).codigo()).isEqualTo(409);
        assertThat(protocolo(registrar(chave, CORPO))).isEqualTo(protocolo);
    }

    @Test
    void protocoloDesconhecidoResponde404() {
        assertThat(consultar(UUID.randomUUID().toString()).codigo()).isEqualTo(404);
    }

    // Se a requisição recusada tivesse sido registrada, a mesma chave com outro conteúdo daria 409.
    @ParameterizedTest(name = "{0}")
    @MethodSource("adulteracoes")
    void semAssinaturaValidaNadaERegistrado(String nome,
            BiFunction<HttpRequest.Builder, Long, HttpRequest.Builder> adulterar) {
        HttpRequest.Builder assinada = central.assinadaComChave("POST", CAMINHO, chave, CORPO);
        long agora = relogio.instant().getEpochSecond();

        assertThat(central.enviar(adulterar.apply(assinada, agora).build()).join().codigo()).isEqualTo(401);
        assertThat(registrar(chave, OUTRO_CORPO).codigo()).isEqualTo(202);
    }

    static Stream<Arguments> adulteracoes() {
        return Stream.of(
                adulteracao("assinatura errada", (r, agora) -> r.setHeader("X-Assinatura", "0".repeat(64))),
                adulteracao("corpo adulterado",
                        (r, agora) -> r.POST(HttpRequest.BodyPublishers.ofString(corpo("BENEF-001-P03")))),
                adulteracao("sem assinatura", (r, agora) -> {
                    HttpRequest original = r.build();
                    return HttpRequest.newBuilder(original, (n, v) -> !n.equalsIgnoreCase("X-Assinatura"));
                }),
                adulteracao("timestamp trocado", (r, agora) -> r.setHeader("X-Timestamp", String.valueOf(agora - 1))));
    }

    @Test
    void timestampVencidoNaoERegistrado() {
        HttpRequest antiga = central.assinadaComChave("POST", CAMINHO, chave, CORPO).build();
        relogio.avancar(Duration.ofSeconds(301));

        assertThat(central.enviar(antiga).join().codigo()).isEqualTo(401);
        assertThat(registrar(chave, OUTRO_CORPO).codigo()).isEqualTo(202);
    }

    // O Spring junta os valores repetidos em "a,b", uma chave que a assinatura não cobriu.
    @Test
    void segundaChaveDeIdempotenciaNaoCriaOutraOperacao() {
        String segundaChave = UUID.randomUUID().toString();
        HttpRequest repetida = central.assinadaComChave("POST", CAMINHO, chave, CORPO)
                .header("Idempotency-Key", segundaChave).build();

        assertThat(central.enviar(repetida).join().codigo()).isEqualTo(401);
        assertThat(registrar(chave + "," + segundaChave, OUTRO_CORPO).codigo()).isEqualTo(202);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{}",
        "{\"parcelas\":[\"P\"],\"credorCessionario\":\"C\",\"contaRecebimento\":{\"banco\":\"1\",\"agencia\":\"1\",\"conta\":\"1\"}}",
        "{\"beneficiarioId\":\"B\",\"parcelas\":[],\"credorCessionario\":\"C\",\"contaRecebimento\":{\"banco\":\"1\",\"agencia\":\"1\",\"conta\":\"1\"}}",
        "{\"beneficiarioId\":\"B\",\"parcelas\":[\"\"],\"credorCessionario\":\"C\",\"contaRecebimento\":{\"banco\":\"1\",\"agencia\":\"1\",\"conta\":\"1\"}}",
        "{\"beneficiarioId\":\"B\",\"parcelas\":[null],\"credorCessionario\":\"C\",\"contaRecebimento\":{\"banco\":\"1\",\"agencia\":\"1\",\"conta\":\"1\"}}",
        "{\"beneficiarioId\":\"B\",\"parcelas\":[\"P\"],\"credorCessionario\":\"C\"}",
        "{\"beneficiarioId\":\"B\",\"parcelas\":[\"P\"],\"credorCessionario\":\"C\",\"contaRecebimento\":{\"banco\":\"1\",\"agencia\":\"1\"}}"
    })
    void recusaCorpoInvalido(String corpo) {
        assertThat(registrar(chave, corpo).codigo()).isEqualTo(400);
    }

    @Test
    void recusaSemChaveDeIdempotencia() {
        assertThat(registrarSemChave(CORPO).codigo()).isEqualTo(400);
        assertThat(registrar("", CORPO).codigo()).isEqualTo(400);
    }

    private Resposta registrar(String chave, String corpo) {
        return central.postComChave(CAMINHO, chave, corpo);
    }

    private Resposta registrarSemChave(String corpo) {
        return central.post(CAMINHO, corpo);
    }

    private Resposta consultar(String protocolo) {
        return central.get(CAMINHO + "/" + protocolo);
    }

    private static void assertSituacao(Resposta resposta, String status) {
        assertThat(resposta.codigo()).isEqualTo(200);
        assertThat(resposta.corpo()).isEqualTo("{\"status\":\"%s\",\"motivoRejeicao\":null}".formatted(status));
    }

    private static String protocolo(Resposta registro) {
        return registro.json().get("protocolo").asString();
    }

    private static Arguments adulteracao(String nome,
            BiFunction<HttpRequest.Builder, Long, HttpRequest.Builder> adulterar) {
        return Arguments.of(nome, adulterar);
    }

    private static String corpo(String parcela) {
        return """
                {"beneficiarioId":"BENEF-001","parcelas":["%s"],"credorCessionario":"CREDOR-TESTE",\
                "contaRecebimento":{"banco":"000","agencia":"0000","conta":"00000-0"}}""".formatted(parcela);
    }
}
