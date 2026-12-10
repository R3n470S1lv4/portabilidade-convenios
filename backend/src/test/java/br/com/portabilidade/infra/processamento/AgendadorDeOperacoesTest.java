package br.com.portabilidade.infra.processamento;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.portabilidade.aplicacao.ParametrosDoProcessamento;
import br.com.portabilidade.aplicacao.ProcessarOperacao;
import br.com.portabilidade.aplicacao.porta.FilaDeOperacoes;
import br.com.portabilidade.aplicacao.porta.VersaoDaOperacao;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(OutputCaptureExtension.class)
class AgendadorDeOperacoesTest {

    private static final Instant AGORA = Instant.parse("2030-01-10T15:00:00Z");
    private static final int LIMITE_EM_MILISSEGUNDOS = 10_000;
    private static final int LOTE = 10;
    private static final Duration INTERVALO = Duration.ofMillis(500);
    private static final Duration DURACAO_DA_TOMADA = Duration.ofSeconds(30);
    private static final VersaoDaOperacao PRIMEIRA = new VersaoDaOperacao(new UUID(0, 1), 0);
    private static final VersaoDaOperacao SEGUNDA = new VersaoDaOperacao(new UUID(0, 2), 0);
    private static final VersaoDaOperacao TERCEIRA = new VersaoDaOperacao(new UUID(0, 3), 0);

    private final FilaDeOperacoes fila = mock(FilaDeOperacoes.class);
    private final ProcessarOperacao processarOperacao = mock(ProcessarOperacao.class);
    private final CountDownLatch primeiraComecou = new CountDownLatch(1);
    private final CountDownLatch primeiraPodeTerminar = new CountDownLatch(1);
    private final AtomicBoolean primeiraTerminou = new AtomicBoolean();

    private AgendadorDeOperacoes agendador;

    @BeforeEach
    void criarAgendador() {
        agendador = agendadorCom(2);
    }

    @AfterEach
    void encerrar() {
        primeiraPodeTerminar.countDown();
        agendador.encerrar();
    }

    @Test
    void asProntasSaoProcessadas() {
        prontas(PRIMEIRA, SEGUNDA);

        agendador.distribuirProntas();

        assertProcessada(PRIMEIRA);
        assertProcessada(SEGUNDA);
    }

    @Test
    void umaOperacaoLentaNaoTravaAsOutras() throws InterruptedException {
        prontas(PRIMEIRA, SEGUNDA, TERCEIRA);
        primeiraDemora();

        agendador.distribuirProntas();

        aguardarInicioDaPrimeira();
        assertProcessada(SEGUNDA);
        assertProcessada(TERCEIRA);
    }

    @Test
    void operacaoAindaEmAndamentoNaoEhDistribuidaDeNovo() throws InterruptedException {
        prontas(PRIMEIRA);
        primeiraDemora();
        agendador.distribuirProntas();
        aguardarInicioDaPrimeira();

        prontas(PRIMEIRA, SEGUNDA);
        agendador.distribuirProntas();

        assertProcessada(SEGUNDA);
        verify(processarOperacao).processar(PRIMEIRA);
    }

    @Test
    void operacaoQueTerminouPodeSerDistribuidaDeNovo() {
        prontas(PRIMEIRA);
        agendador.distribuirProntas();
        assertProcessada(PRIMEIRA);
        VersaoDaOperacao depois = PRIMEIRA.seguinte();
        prontas(depois);

        distribuirAteProcessar(depois);
    }

    @Test
    void erroEmUmaOperacaoVaiParaOLogSemAMensagemENaoAfetaAsOutras(CapturedOutput saida) {
        agendador = trocarPorAgendadorComUmaThread();
        prontas(PRIMEIRA, SEGUNDA);
        doThrow(new IllegalStateException("dado sensível")).when(processarOperacao).processar(PRIMEIRA);

        agendador.distribuirProntas();

        assertProcessada(SEGUNDA);
        assertThat(saida).contains(PRIMEIRA.id().toString()).contains("IllegalStateException")
                .doesNotContain("dado sensível");
    }

    @Test
    void erroDoBancoVaiParaOLogComACausaEOsCodigosDoSql(CapturedOutput saida) {
        prontas(PRIMEIRA);
        SQLException erroSql = new SQLException("dado sensível", "22001", 12345);
        doThrow(new DataIntegrityViolationException("dado sensível", erroSql))
                .when(processarOperacao).processar(PRIMEIRA);

        agendador.distribuirProntas();

        await().untilAsserted(() -> assertThat(saida)
                .contains("DataIntegrityViolationException", "java.sql.SQLException")
                .contains("SQLState 22001", "código 12345"));
        assertThat(saida).doesNotContain("dado sensível");
    }

    @Test
    void operacaoComErroPodeSerDistribuidaDeNovo() {
        prontas(PRIMEIRA);
        doThrow(new IllegalStateException("falha de teste")).when(processarOperacao).processar(PRIMEIRA);
        agendador.distribuirProntas();
        assertProcessada(PRIMEIRA);
        VersaoDaOperacao depois = PRIMEIRA.seguinte();
        prontas(depois);

        distribuirAteProcessar(depois);
    }

    @Test
    void erroNaBuscaVaiParaOLogSemAMensagemENaoDerrubaOAgendador(CapturedOutput saida) {
        when(fila.buscarProntas(any(), anyInt()))
                .thenThrow(new IllegalStateException("dado sensível"))
                .thenReturn(List.of(PRIMEIRA));

        assertThatCode(() -> agendador.distribuirProntas()).doesNotThrowAnyException();
        agendador.distribuirProntas();

        assertProcessada(PRIMEIRA);
        assertThat(saida).contains("IllegalStateException").doesNotContain("dado sensível");
    }

    @Test
    void aoEncerrarEsperaAQueEstaEmAndamentoEDescartaAsQueNaoComecaram() throws InterruptedException {
        agendador = trocarPorAgendadorComUmaThread();
        prontas(PRIMEIRA, SEGUNDA);
        primeiraDemora();
        agendador.distribuirProntas();
        aguardarInicioDaPrimeira();

        Thread encerramento = new Thread(agendador::encerrar);
        encerramento.start();
        await().until(() -> encerramento.getState() == Thread.State.TIMED_WAITING);
        primeiraPodeTerminar.countDown();
        encerramento.join(LIMITE_EM_MILISSEGUNDOS);

        assertThat(encerramento.isAlive()).isFalse();
        assertThat(primeiraTerminou).isTrue();
        verify(processarOperacao, never()).processar(SEGUNDA);
    }

    @Test
    void aoEncerrarInterrompeAQuePassaDoPrazo() throws InterruptedException {
        agendador.encerrar();
        agendador = agendadorCom(1, Duration.ofMillis(50));
        prontas(PRIMEIRA);
        CountDownLatch interrompida = new CountDownLatch(1);
        doAnswer(chamada -> {
            primeiraComecou.countDown();
            try {
                primeiraPodeTerminar.await();
            } catch (InterruptedException e) {
                interrompida.countDown();
            }
            return null;
        }).when(processarOperacao).processar(PRIMEIRA);
        agendador.distribuirProntas();
        aguardarInicioDaPrimeira();

        agendador.encerrar();

        assertThat(interrompida.await(LIMITE_EM_MILISSEGUNDOS, TimeUnit.MILLISECONDS)).isTrue();
    }

    private AgendadorDeOperacoes trocarPorAgendadorComUmaThread() {
        agendador.encerrar();
        return agendadorCom(1);
    }

    private AgendadorDeOperacoes agendadorCom(int threads) {
        return agendadorCom(threads, Duration.ofSeconds(10));
    }

    private AgendadorDeOperacoes agendadorCom(int threads, Duration prazoDeEncerramento) {
        Clock relogio = Clock.fixed(AGORA, ZoneOffset.UTC);
        return new AgendadorDeOperacoes(fila, processarOperacao, relogio,
                new ParametrosDoProcessamento(INTERVALO, threads, LOTE, DURACAO_DA_TOMADA, prazoDeEncerramento));
    }

    private void prontas(VersaoDaOperacao... prontas) {
        when(fila.buscarProntas(AGORA, LOTE)).thenReturn(List.of(prontas));
    }

    private void primeiraDemora() {
        doAnswer(chamada -> {
            primeiraComecou.countDown();
            boolean liberada = primeiraPodeTerminar.await(LIMITE_EM_MILISSEGUNDOS, TimeUnit.MILLISECONDS);
            primeiraTerminou.set(liberada);
            return null;
        }).when(processarOperacao).processar(PRIMEIRA);
    }

    private void aguardarInicioDaPrimeira() throws InterruptedException {
        assertThat(primeiraComecou.await(LIMITE_EM_MILISSEGUNDOS, TimeUnit.MILLISECONDS)).isTrue();
    }

    private void assertProcessada(VersaoDaOperacao operacao) {
        verify(processarOperacao, timeout(LIMITE_EM_MILISSEGUNDOS)).processar(operacao);
    }

    // A thread pode levar um instante entre processar a operação e liberá-la: uma rodada só poderia vir cedo demais.
    private void distribuirAteProcessar(VersaoDaOperacao operacao) {
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            agendador.distribuirProntas();
            verify(processarOperacao, atLeastOnce()).processar(operacao);
        });
    }
}
