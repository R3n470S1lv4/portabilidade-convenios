package br.com.centralsimulada;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.centralsimulada.assinatura.Assinador;
import br.com.centralsimulada.assinatura.TextoAssinado;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Cliente HTTP que assina as requisições e confere a assinatura de toda resposta que não seja 401. */
public class ClienteDaCentral {

    private static final String SEM_CORPO = "";

    private final HttpClient http = HttpClient.newHttpClient();
    private final int porta;
    private final Assinador assinador;
    private final Clock relogio;

    public record Resposta(int codigo, String corpo, String retryAfter) {

        public JsonNode json() {
            return JsonMapper.shared().readTree(corpo);
        }
    }

    ClienteDaCentral(int porta, Assinador assinador, Clock relogio) {
        this.porta = porta;
        this.assinador = assinador;
        this.relogio = relogio;
    }

    public Resposta get(String caminho) {
        HttpRequest requisicao = assinada("GET", caminho, SEM_CORPO).build();
        return enviar(requisicao).join();
    }

    public Resposta post(String caminho, String corpo) {
        return postAssincrono(caminho, corpo).join();
    }

    public Resposta postComChave(String caminho, String chave, String corpo) {
        return postComChaveAssincrono(caminho, chave, corpo).join();
    }

    public CompletableFuture<Resposta> postAssincrono(String caminho, String corpo) {
        HttpRequest requisicao = assinada("POST", caminho, corpo).build();
        return enviar(requisicao);
    }

    public CompletableFuture<Resposta> postComChaveAssincrono(String caminho, String chave, String corpo) {
        HttpRequest requisicao = assinadaComChave("POST", caminho, chave, corpo).build();
        return enviar(requisicao);
    }

    /** Requisição assinada, que o teste ainda pode adulterar antes de enviar. */
    public HttpRequest.Builder assinada(String metodo, String caminho, String corpo) {
        String timestamp = agora();
        String correlacao = UUID.randomUUID().toString();
        String texto = TextoAssinado.daRequisicaoSemIdempotencia(metodo, caminho, timestamp, correlacao, bytes(corpo));
        return requisicao(metodo, caminho, corpo)
                .header("X-Timestamp", timestamp)
                .header("X-Correlacao", correlacao)
                .header("X-Assinatura", assinador.assinar(texto));
    }

    /** Como {@link #assinada}, com chave de idempotência. */
    public HttpRequest.Builder assinadaComChave(String metodo, String caminho, String chave, String corpo) {
        String timestamp = agora();
        String correlacao = UUID.randomUUID().toString();
        String texto = TextoAssinado.daRequisicao(metodo, caminho, timestamp, correlacao, chave, bytes(corpo));
        return requisicao(metodo, caminho, corpo)
                .header("X-Timestamp", timestamp)
                .header("X-Correlacao", correlacao)
                .header("Idempotency-Key", chave)
                .header("X-Assinatura", assinador.assinar(texto));
    }

    public CompletableFuture<Resposta> enviar(HttpRequest requisicao) {
        return http.sendAsync(requisicao, HttpResponse.BodyHandlers.ofByteArray()).thenApply(this::conferida);
    }

    private Resposta conferida(HttpResponse<byte[]> resposta) {
        boolean respostaAssinada = resposta.statusCode() != 401;
        if (respostaAssinada) {
            conferirAssinatura(resposta);
        }
        String corpo = new String(resposta.body(), StandardCharsets.UTF_8);
        return new Resposta(resposta.statusCode(), corpo, cabecalho(resposta, "Retry-After"));
    }

    private void conferirAssinatura(HttpResponse<byte[]> resposta) {
        String correlacao = resposta.request().headers().firstValue("X-Correlacao").orElseThrow();
        String texto = TextoAssinado.daResposta(resposta.statusCode(), correlacao,
                cabecalho(resposta, "X-Timestamp"), cabecalho(resposta, "Retry-After"), resposta.body());

        assertThat(cabecalho(resposta, "X-Correlacao")).isEqualTo(correlacao);
        assertThat(cabecalho(resposta, "X-Assinatura")).isEqualTo(assinador.assinar(texto));
    }

    /** Vazio quando a resposta não traz o cabeçalho. */
    private static String cabecalho(HttpResponse<byte[]> resposta, String nome) {
        return resposta.headers().firstValue(nome).orElse("");
    }

    private HttpRequest.Builder requisicao(String metodo, String caminho, String corpo) {
        URI endereco = URI.create("http://127.0.0.1:" + porta + caminho);
        return HttpRequest.newBuilder(endereco)
                .method(metodo, HttpRequest.BodyPublishers.ofString(corpo))
                .header("Content-Type", "application/json");
    }

    private String agora() {
        return String.valueOf(relogio.instant().getEpochSecond());
    }

    private static byte[] bytes(String corpo) {
        return corpo.getBytes(StandardCharsets.UTF_8);
    }
}
