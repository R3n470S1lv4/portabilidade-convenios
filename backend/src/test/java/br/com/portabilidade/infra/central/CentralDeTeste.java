package br.com.portabilidade.infra.central;

import br.com.portabilidade.aplicacao.porta.CentralConvenios;
import br.com.portabilidade.config.ChaveAssinatura;
import br.com.portabilidade.config.ChaveDeTeste;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import org.springframework.http.client.ClientHttpRequestFactory;
import tools.jackson.databind.json.JsonMapper;

/** Servidor HTTP local que faz o papel da Central, com o relógio parado. */
final class CentralDeTeste implements AutoCloseable {

    static final Instant AGORA = Instant.ofEpochSecond(1_700_000_000);

    private static final Clock RELOGIO = Clock.fixed(AGORA, ZoneOffset.UTC);
    private static final Duration PRAZO_FOLGADO = Duration.ofSeconds(10);

    private final ChaveAssinatura chave = new ChaveAssinatura(ChaveDeTeste.aleatoria(64));
    private final Assinador outraChave = new Assinador(new ChaveAssinatura(ChaveDeTeste.aleatoria(64)));
    private final List<TrocaHttp> recebidas = new CopyOnWriteArrayList<>();
    private final ExecutorService executor = Executors.newCachedThreadPool();
    private final HttpServer servidor;

    private volatile Consumer<TrocaHttp> comportamento = troca -> { };

    CentralDeTeste() {
        try {
            servidor = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException e) {
            throw new IllegalStateException("não foi possível iniciar a Central de teste", e);
        }
        servidor.setExecutor(executor);
        servidor.createContext("/", exchange -> {
            TrocaHttp troca = new TrocaHttp(exchange);
            recebidas.add(troca);
            comportamento.accept(troca);
        });
        servidor.start();
    }

    Assinador assinador() {
        return new Assinador(chave);
    }

    CentralConvenios cliente() {
        return clienteComTimeout(PRAZO_FOLGADO);
    }

    CentralConvenios clienteComTimeout(Duration timeoutResposta) {
        return new CentralConfig()
                .centralConvenios(propriedades(timeoutResposta), chave, RELOGIO, new JsonMapper());
    }

    CentralConvenios clienteComConexao(ClientHttpRequestFactory conexao) {
        return CentralConfig.montar(propriedades(PRAZO_FOLGADO), conexao, chave, RELOGIO, new JsonMapper());
    }

    void responder(RespostaDeTeste resposta) {
        comportamento = troca -> resposta.enviar(troca, assinador(), outraChave, AGORA.getEpochSecond());
    }

    void naoResponder() {
        comportamento = troca -> { };
    }

    void iniciarRespostaSemConcluir(int codigo) {
        comportamento = troca -> troca.iniciarResposta(codigo);
    }

    List<TrocaHttp> recebidas() {
        return recebidas;
    }

    TrocaHttp ultimaRecebida() {
        return recebidas.get(recebidas.size() - 1);
    }

    private CentralProperties propriedades(Duration timeoutResposta) {
        URI url = URI.create("http://127.0.0.1:" + servidor.getAddress().getPort());
        return new CentralProperties(url, PRAZO_FOLGADO, timeoutResposta);
    }

    @Override
    public void close() {
        servidor.stop(0);
        executor.shutdownNow();
    }
}
