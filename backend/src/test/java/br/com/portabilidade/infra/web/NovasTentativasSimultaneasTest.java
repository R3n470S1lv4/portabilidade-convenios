package br.com.portabilidade.infra.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.portabilidade.aplicacao.porta.FilaDeOperacoes;
import br.com.portabilidade.aplicacao.porta.ResultadoRegistro.Aceito;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.AopTestUtils;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** CA-06.8: os dois cliques leem a operação parada antes que qualquer um grave. */
class NovasTentativasSimultaneasTest extends TesteDeAcompanhamento {

    @MockitoSpyBean
    private FilaDeOperacoes filaObservada;

    @Test
    void doisCliquesGeramUmaSoTentativaEUmSoEvento() {
        String id = criarOperacaoComFalhaNoEnvio();
        clearInvocations(central);
        when(central.registrar(any())).thenReturn(new Aceito(PROTOCOLO));
        soSegueQuandoOsDoisTiveremLido();

        List<MvcTestResult> respostas = clicarDuasVezesAoMesmoTempo(id);
        processarProntas();

        assertThat(respostas).allSatisfy(resposta -> {
            assertThat(resposta).hasStatus(202);
            assertSituacaoDoAcompanhamento(resposta, "NOVA_TENTATIVA");
        });
        assertThat(lerTiposDosEventos(consultarOperacao(id))).containsExactly(
                "OPERACAO_SOLICITADA", "FALHA_INTEGRACAO", "NOVA_TENTATIVA", "PROTOCOLO_RECEBIDO");
        verify(central, times(1)).registrar(any());
    }

    private void soSegueQuandoOsDoisTiveremLido() {
        CyclicBarrier osDoisLeram = new CyclicBarrier(2);
        AtomicInteger leituras = new AtomicInteger();
        // Abaixo do proxy de transação, que recusaria a chamada feita aqui só para configurar o teste.
        FilaDeOperacoes semTransacao = AopTestUtils.getUltimateTargetObject(filaObservada);
        doAnswer(chamada -> {
            Object lida = chamada.callRealMethod();
            boolean ehDosDoisPrimeiros = leituras.incrementAndGet() <= 2;
            if (ehDosDoisPrimeiros) {
                osDoisLeram.await(10, TimeUnit.SECONDS);
            }
            return lida;
        }).when(semTransacao).buscar(any());
    }

    private List<MvcTestResult> clicarDuasVezesAoMesmoTempo(String id) {
        ExecutorService threads = Executors.newFixedThreadPool(2);
        try {
            CompletableFuture<MvcTestResult> primeiro =
                    CompletableFuture.supplyAsync(() -> tentarNovamente(id), threads);
            CompletableFuture<MvcTestResult> segundo =
                    CompletableFuture.supplyAsync(() -> tentarNovamente(id), threads);
            return List.of(primeiro.join(), segundo.join());
        } finally {
            threads.shutdownNow();
        }
    }
}
