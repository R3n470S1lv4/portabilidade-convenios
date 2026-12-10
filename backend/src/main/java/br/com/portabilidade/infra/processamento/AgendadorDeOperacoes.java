package br.com.portabilidade.infra.processamento;

import br.com.portabilidade.aplicacao.ParametrosDoProcessamento;
import br.com.portabilidade.aplicacao.ProcessarOperacao;
import br.com.portabilidade.aplicacao.porta.FilaDeOperacoes;
import br.com.portabilidade.aplicacao.porta.VersaoDaOperacao;
import br.com.portabilidade.infra.log.LogDeErros;
import jakarta.annotation.PreDestroy;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.CustomizableThreadFactory;

/** De tempos em tempos, distribui as operações prontas entre as threads que as processam. */
class AgendadorDeOperacoes {

    private static final Logger LOG = LoggerFactory.getLogger(AgendadorDeOperacoes.class);

    private final FilaDeOperacoes fila;
    private final ProcessarOperacao processarOperacao;
    private final Clock relogio;
    private final int lote;
    private final Duration prazoDeEncerramento;
    private final ThreadPoolExecutor threads;

    // Sem isto, com as threads ocupadas, a mesma operação se acumularia à espera delas, uma vez por rodada.
    private final Set<UUID> distribuidas = ConcurrentHashMap.newKeySet();

    AgendadorDeOperacoes(FilaDeOperacoes fila, ProcessarOperacao processarOperacao, Clock relogio,
            ParametrosDoProcessamento parametros) {
        this.fila = fila;
        this.processarOperacao = processarOperacao;
        this.relogio = relogio;
        this.lote = parametros.lote();
        this.prazoDeEncerramento = parametros.prazoDeEncerramento();
        this.threads = criarThreads(parametros.threads());
    }

    private static ThreadPoolExecutor criarThreads(int quantidade) {
        return new ThreadPoolExecutor(quantidade, quantidade, 0, TimeUnit.SECONDS, new LinkedBlockingQueue<>(),
                new CustomizableThreadFactory("processador-"));
    }

    @Scheduled(fixedDelayString = "${portabilidade.processador.intervalo}")
    void distribuirProntas() {
        try {
            List<VersaoDaOperacao> prontas = fila.buscarProntas(relogio.instant(), lote);
            prontas.forEach(this::distribuir);
        } catch (RuntimeException e) {
            LogDeErros.registrarSemAMensagem(LOG, "Erro inesperado ao buscar as operações prontas", e);
        }
    }

    private void distribuir(VersaoDaOperacao pronta) {
        boolean aindaNaoDistribuida = distribuidas.add(pronta.id());
        if (aindaNaoDistribuida) {
            threads.execute(() -> processar(pronta));
        }
    }

    private void processar(VersaoDaOperacao pronta) {
        try {
            processarOperacao.processar(pronta);
        } catch (RuntimeException e) {
            LogDeErros.registrarSemAMensagem(LOG, "Erro inesperado ao processar a operação " + pronta.id(), e);
        } finally {
            distribuidas.remove(pronta.id());
        }
    }

    /** Espera as que estão em andamento. As que não começaram continuam no banco, para a próxima execução. */
    @PreDestroy
    void encerrar() {
        threads.shutdown();
        threads.getQueue().clear();
        try {
            boolean terminaram = threads.awaitTermination(prazoDeEncerramento.toMillis(), TimeUnit.MILLISECONDS);
            if (!terminaram) {
                threads.shutdownNow();
            }
        } catch (InterruptedException e) {
            threads.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
