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
        return enviar(assinada("GET", caminho, null, "").build()).join();
    }

    public Resposta post(String caminho, String chave, String corpo) {
        return postAssincrono(caminho, chave, corpo).join();
    }

    public CompletableFuture<Resposta> postAssincrono(String caminho, String chave, String corpo) {
        return enviar(assinada("POST", caminho, chave, corpo).build());
    }

    /** Requisição assinada, que o teste ainda pode adulterar antes de enviar. */
    public HttpRequest.Builder assinada(String metodo, String caminho, String chave, String corpo) {
        String timestamp = String.valueOf(relogio.instant().getEpochSecond());
        String correlacao = UUID.randomUUID().toString();
        HttpRequest.Builder requisicao = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + porta + caminho))
                .method(metodo, corpo.isEmpty()
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(corpo))
                .header("Content-Type", "application/json")
                .header("X-Timestamp", timestamp)
                .header("X-Correlacao", correlacao)
                .header("X-Assinatura", assinador.assinar(TextoAssinado.daRequisicao(metodo, caminho, timestamp,
                        correlacao, chave, corpo.getBytes(StandardCharsets.UTF_8))));
        return chave == null ? requisicao : requisicao.header("Idempotency-Key", chave);
    }

    public CompletableFuture<Resposta> enviar(HttpRequest requisicao) {
        return http.sendAsync(requisicao, HttpResponse.BodyHandlers.ofByteArray()).thenApply(this::conferida);
    }

    private Resposta conferida(HttpResponse<byte[]> resposta) {
        if (resposta.statusCode() != 401) {
            String correlacao = resposta.request().headers().firstValue("X-Correlacao").orElseThrow();
            assertThat(resposta.headers().firstValue("X-Correlacao")).hasValue(correlacao);
            assertThat(resposta.headers().firstValue("X-Assinatura")).hasValue(
                    assinador.assinar(TextoAssinado.daResposta(resposta.statusCode(), correlacao,
                            resposta.headers().firstValue("X-Timestamp").orElseThrow(),
                            resposta.headers().firstValue("Retry-After").orElse(null), resposta.body())));
        }
        return new Resposta(resposta.statusCode(), new String(resposta.body(), StandardCharsets.UTF_8),
                resposta.headers().firstValue("Retry-After").orElse(null));
    }
}
