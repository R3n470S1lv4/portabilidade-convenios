package br.com.portabilidade.infra.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;

import br.com.portabilidade.aplicacao.porta.ParcelasReservadas;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * Pedidos que se cruzam. Uma parte usa threads; a outra encaixa um pedido no meio de outro, na mesma thread, para
 * reproduzir sempre o mesmo cruzamento.
 */
class OperacoesSimultaneasTest extends TesteDeOperacoes {

    private static final int QUANTIDADE = 4;
    private static final Set<String> NENHUMA = Set.of();

    @MockitoSpyBean
    private ParcelasReservadas parcelasReservadas;

    @Test
    void mesmaChaveEmParaleloCriaUmaSoEDevolveAMesmaATodos() {
        centralSoRespondeQuandoTodosChegarem(QUANTIDADE);

        List<MvcTestResult> respostas = executarEmParalelo(
                Collections.nCopies(QUANTIDADE, () -> criarOperacao(CHAVE, pedidoDe("P01", "P02"))));

        assertThat(respostas).extracting(resposta -> resposta.getResponse().getStatus())
                .containsExactlyInAnyOrder(201, 200, 200, 200);
        assertThat(respostas).extracting(TesteDeOperacoes::obterId).containsOnly(obterId(respostas.get(0)));
        assertThat(banco.contarOperacoes()).isEqualTo(1);
        assertThat(banco.contarReservas()).isEqualTo(2);
        assertThat(banco.contarEventos()).isEqualTo(1);
    }

    @Test
    void chavesDiferentesComParcelaEmComumEmParaleloCriamUmaSo() {
        centralSoRespondeQuandoTodosChegarem(2);

        List<MvcTestResult> respostas = executarEmParalelo(List.of(
                () -> criarOperacao(CHAVE, pedidoDe("P01", "P02")),
                () -> criarOperacao(OUTRA_CHAVE, pedidoDe("P02", "P03"))));

        assertThat(respostas).extracting(resposta -> resposta.getResponse().getStatus())
                .containsExactlyInAnyOrder(201, 422);
        assertThat(respostas).filteredOn(resposta -> resposta.getResponse().getStatus() == 422)
                .allSatisfy(recusada ->
                        assertInelegiveis(recusada, List.of(inelegivel("P02", "EM_OPERACAO"))));
        assertThat(banco.contarOperacoes()).isEqualTo(1);
        assertThat(banco.contarReservas()).isEqualTo(2);
        assertThat(banco.contarEventos()).isEqualTo(1);
    }

    @Test
    void reenvioQueEncontraAsParcelasJaReservadasPelaMesmaChaveRecebeAExistente() {
        List<MvcTestResult> primeiro = new ArrayList<>();
        duranteAConsultaDaAgenda(() -> primeiro.add(criarOperacao(CHAVE, pedidoDe("P01"))));

        MvcTestResult reenvio = criarOperacao(CHAVE, pedidoDe("P01"));

        assertRecebeuAExistente(reenvio, primeiro.get(0));
    }

    @Test
    void reenvioQueColideNaGravacaoRecebeAExistente() {
        List<MvcTestResult> primeiro = new ArrayList<>();
        logoAposLerAsReservas(() -> primeiro.add(criarOperacao(CHAVE, pedidoDe("P01"))));

        MvcTestResult reenvio = criarOperacao(CHAVE, pedidoDe("P01"));

        assertRecebeuAExistente(reenvio, primeiro.get(0));
    }

    @Test
    void mesmaChaveComOutroConteudoNoMeioDoCaminhoDevolve409() {
        logoAposLerAsReservas(() -> assertCriada(criarOperacao(CHAVE, pedidoDe("P01"))));

        assertRecusada(criarOperacao(CHAVE, pedidoDe("P02")), 409, "CHAVE_IDEMPOTENCIA_CONFLITO");
        assertThat(banco.contarOperacoes()).isEqualTo(1);
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void colisaoDeParcelaNaGravacaoInformaAParcelaENaoMostraAContaNoLog(CapturedOutput saida) {
        logoAposLerAsReservas(() -> assertCriada(criarOperacao(OUTRA_CHAVE, pedidoDe("P02"))));

        MvcTestResult resposta = criarOperacao(CHAVE, pedidoDe("P01", "P02"));

        assertInelegiveis(resposta, List.of(inelegivel("P02", "EM_OPERACAO")));
        assertThat(banco.contarOperacoes()).isEqualTo(1);
        assertThat(banco.contarReservas()).isEqualTo(1);
        assertThat(saida).doesNotContain(CONTA, BENEFICIARIO, "Unique index");
        assertThat(resposta).bodyText().doesNotContain(CONTA);
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void colisaoSemExplicacaoDevolve500SemMostrarAConta(CapturedOutput saida) {
        banco.reservar(BENEFICIARIO, "P01");
        doReturn(NENHUMA).when(parcelasReservadas).buscarIdsPorBeneficiario(BENEFICIARIO);

        MvcTestResult resposta = criarOperacao(CHAVE, pedidoDe("P01"));

        assertRecusada(resposta, 500, "ERRO_INTERNO");
        assertThat(banco.contarOperacoes()).isZero();
        assertThat(saida).contains("RegistroDuplicadoException").doesNotContain(CONTA, BENEFICIARIO);
        assertThat(resposta).bodyText().doesNotContain(CONTA);
    }

    private void assertRecebeuAExistente(MvcTestResult reenvio, MvcTestResult primeiro) {
        assertCriada(primeiro);
        assertThat(reenvio).hasStatus(200);
        assertThat(obterId(reenvio)).isEqualTo(obterId(primeiro));
        assertThat(banco.contarOperacoes()).isEqualTo(1);
        assertThat(banco.contarReservas()).isEqualTo(1);
    }

    private void centralSoRespondeQuandoTodosChegarem(int quantidade) {
        CyclicBarrier todosChegaram = new CyclicBarrier(quantidade);
        when(central.consultarAgenda(BENEFICIARIO)).thenAnswer(chamada -> {
            todosChegaram.await(10, TimeUnit.SECONDS);
            return AGENDA;
        });
    }

    private void duranteAConsultaDaAgenda(Runnable outroPedido) {
        AtomicBoolean primeiraConsulta = new AtomicBoolean(true);
        when(central.consultarAgenda(BENEFICIARIO)).thenAnswer(chamada -> {
            if (primeiraConsulta.getAndSet(false)) {
                outroPedido.run();
            }
            return AGENDA;
        });
    }

    /** O pedido em teste só vê as reservas de antes do outro e, por isso, só descobre a colisão ao gravar. */
    private void logoAposLerAsReservas(Runnable outroPedido) {
        AtomicBoolean primeiraLeitura = new AtomicBoolean(true);
        doAnswer(chamada -> {
            Object reservasDeAntes = chamada.callRealMethod();
            if (primeiraLeitura.getAndSet(false)) {
                outroPedido.run();
            }
            return reservasDeAntes;
        }).when(parcelasReservadas).buscarIdsPorBeneficiario(BENEFICIARIO);
    }

    private static List<MvcTestResult> executarEmParalelo(List<Supplier<MvcTestResult>> pedidos) {
        ExecutorService executor = Executors.newFixedThreadPool(pedidos.size());
        try {
            List<CompletableFuture<MvcTestResult>> emAndamento = pedidos.stream()
                    .map(pedido -> CompletableFuture.supplyAsync(pedido, executor))
                    .toList();
            return emAndamento.stream().map(CompletableFuture::join).toList();
        } finally {
            executor.shutdownNow();
        }
    }
}
