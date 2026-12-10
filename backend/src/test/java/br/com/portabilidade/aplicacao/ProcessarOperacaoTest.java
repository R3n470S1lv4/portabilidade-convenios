package br.com.portabilidade.aplicacao;

import static br.com.portabilidade.dominio.operacao.TipoEvento.ACOMPANHAMENTO_PAUSADO;
import static br.com.portabilidade.dominio.operacao.TipoEvento.CONTA_ATUALIZADA;
import static br.com.portabilidade.dominio.operacao.TipoEvento.OPERACAO_SOLICITADA;
import static br.com.portabilidade.dominio.operacao.TipoEvento.PROTOCOLO_RECEBIDO;
import static br.com.portabilidade.dominio.operacao.TipoEvento.TENTATIVAS_ESGOTADAS;
import static br.com.portabilidade.dominio.operacao.TipoFalha.INDISPONIBILIDADE;
import static br.com.portabilidade.dominio.operacao.TipoFalha.RESPOSTA_INESPERADA;
import static br.com.portabilidade.dominio.operacao.TipoFalha.TIMEOUT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import br.com.portabilidade.aplicacao.porta.PedidoPortabilidade;
import br.com.portabilidade.aplicacao.porta.ResultadoConsulta;
import br.com.portabilidade.aplicacao.porta.ResultadoConsulta.Confirmada;
import br.com.portabilidade.aplicacao.porta.ResultadoConsulta.Pendente;
import br.com.portabilidade.aplicacao.porta.ResultadoConsulta.Rejeitada;
import br.com.portabilidade.aplicacao.porta.ResultadoRegistro;
import br.com.portabilidade.aplicacao.porta.ResultadoRegistro.Aceito;
import br.com.portabilidade.aplicacao.porta.ResultadoRegistro.Recusado;
import br.com.portabilidade.aplicacao.porta.VersaoDaOperacao;
import br.com.portabilidade.dominio.operacao.EventoOperacao;
import br.com.portabilidade.dominio.operacao.MotivoRejeicao;
import br.com.portabilidade.dominio.operacao.OperacaoPortabilidade;
import br.com.portabilidade.dominio.operacao.PoliticaAcompanhamento;
import br.com.portabilidade.dominio.operacao.SituacaoAcompanhamento;
import br.com.portabilidade.dominio.operacao.StatusOperacao;
import br.com.portabilidade.dominio.operacao.TipoEvento;
import br.com.portabilidade.dominio.operacao.TipoFalha;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

class ProcessarOperacaoTest extends TesteDoProcessamento {

    private static final MotivoRejeicao MOTIVO = MotivoRejeicao.informado("Margem insuficiente");
    private static final long UMA_HORA_EM_SEGUNDOS = 3600;

    // --- registro

    @Test
    void operacaoSemProtocoloEhRegistradaNaCentralComAChaveOriginal() {
        when(central.registrar(any())).thenReturn(new Aceito(PROTOCOLO));
        criarOperacao(CHAVE, "P01", "P02");

        processarProntas();

        verify(central).registrar(new PedidoPortabilidade(CHAVE, OperacaoDeTeste.BENEFICIARIO,
                List.of("P01", "P02"), OperacaoDeTeste.CREDORA, OperacaoDeTeste.CONTA));
        OperacaoPortabilidade operacao = lerOperacao();
        assertThat(operacao.situacao().status()).isEqualTo(StatusOperacao.PENDENTE);
        assertThat(operacao.situacao().protocolo()).contains(PROTOCOLO);
        assertThat(operacao.acompanhamento().proximaExecucaoEm()).contains(INICIO.plusSeconds(2));
        assertThat(lerTiposDosEventos()).containsExactly(OPERACAO_SOLICITADA, PROTOCOLO_RECEBIDO);
    }

    @Test
    void registroRecusadoRejeitaELiberaAsParcelas() {
        when(central.registrar(any())).thenReturn(new Recusado(MOTIVO));
        criarOperacao(CHAVE, "P01", "P02");

        processarProntas();

        assertRejeitadaComParcelasLiberadas();
        verify(central, never()).consultar(any());
    }

    /** CA-03.7: a Central registrou, mas a resposta se perdeu. */
    @Test
    void timeoutNoRegistroReenviaAMesmaChaveERecebeOMesmoProtocolo() {
        Map<UUID, String> protocolosDaCentral = new HashMap<>();
        when(central.registrar(any())).thenAnswer(chamada -> {
            PedidoPortabilidade pedido = chamada.getArgument(0);
            boolean primeiroEnvio = protocolosDaCentral.isEmpty();
            String protocolo = protocolosDaCentral.computeIfAbsent(pedido.chaveIdempotencia(),
                    chave -> "PROT-" + (protocolosDaCentral.size() + 1));
            return primeiroEnvio ? falhaNoRegistro(TIMEOUT) : new Aceito(protocolo);
        });
        criarOperacao(CHAVE, "P01");

        processarProntas();
        avancarSegundos(1);
        processarProntas();

        verify(central, times(2)).registrar(any());
        assertThat(protocolosDaCentral).containsExactly(Map.entry(CHAVE, PROTOCOLO));
        assertThat(lerOperacao().situacao().protocolo()).contains(PROTOCOLO);
        assertThat(lerTiposDosEventos())
                .containsExactly(OPERACAO_SOLICITADA, TipoEvento.FALHA_INTEGRACAO, PROTOCOLO_RECEBIDO);
    }

    // --- consulta

    @Test
    void pendenteAgendaNovaConsulta() {
        criarOperacaoComProtocolo();
        when(central.consultar(PROTOCOLO)).thenReturn(Pendente.semEspera());

        processarProntas();

        assertThat(lerOperacao().situacao().status()).isEqualTo(StatusOperacao.PENDENTE);
        assertProntaSomenteDaquiA(2);
    }

    @Test
    void pendenteRespeitaAEsperaPedidaPelaCentral() {
        criarOperacaoComProtocolo();
        when(central.consultar(PROTOCOLO)).thenReturn(Pendente.comEspera(Duration.ofSeconds(45)));

        processarProntas();

        assertProntaSomenteDaquiA(45);
    }

    @Test
    void esperaPedidaEnormeEhLimitada() {
        criarOperacaoComProtocolo();
        when(central.consultar(PROTOCOLO)).thenReturn(Pendente.comEspera(Duration.ofSeconds(Integer.MAX_VALUE)));

        processarProntas();

        assertProntaSomenteDaquiA(60);
    }

    @Test
    void confirmadaAtualizaAContaSemChamadaExtra() {
        criarOperacaoComProtocolo();
        when(central.consultar(PROTOCOLO)).thenReturn(new Confirmada());

        processarProntas();
        avancarSegundos(UMA_HORA_EM_SEGUNDOS);
        processarProntas();

        OperacaoPortabilidade operacao = lerOperacao();
        assertThat(operacao.situacao().status()).isEqualTo(StatusOperacao.CONFIRMADA);
        assertThat(operacao.situacao().contaVigenteDesde()).contains(INICIO.plusSeconds(2));
        assertThat(lerTiposDosEventos()).containsExactly(
                OPERACAO_SOLICITADA, PROTOCOLO_RECEBIDO, TipoEvento.CONFIRMADA, CONTA_ATUALIZADA);
        assertThat(banco.contarReservas()).isEqualTo(1);
        verify(central).registrar(any());
        verify(central).consultar(PROTOCOLO);
        verifyNoMoreInteractions(central);
    }

    @Test
    void rejeitadaLiberaAsParcelasParaOutraOperacao() {
        criarOperacaoComProtocolo();
        when(central.consultar(PROTOCOLO)).thenReturn(new Rejeitada(MOTIVO));

        processarProntas();

        assertRejeitadaComParcelasLiberadas();
        OperacaoPortabilidade outra = criarOperacao(OUTRA_CHAVE, "P01");
        assertThat(banco.obterOperacaoDaReserva(OperacaoDeTeste.BENEFICIARIO, "P01")).isEqualTo(outra.id());
    }

    @Test
    void rejeicaoNaoLiberaAsParcelasDeOutraOperacao() {
        when(central.registrar(any())).thenAnswer(chamada -> {
            PedidoPortabilidade pedido = chamada.getArgument(0);
            return pedido.chaveIdempotencia().equals(CHAVE) ? new Recusado(MOTIVO) : new Aceito(PROTOCOLO);
        });
        criarOperacao(CHAVE, "P01");
        OperacaoPortabilidade outra = criarOperacao(OUTRA_CHAVE, "P02");

        processarProntas();

        assertThat(banco.contarReservas()).isEqualTo(1);
        assertThat(banco.obterOperacaoDaReserva(OperacaoDeTeste.BENEFICIARIO, "P02")).isEqualTo(outra.id());
    }

    /** CA-04.4: a consulta demorou tanto que outra foi feita e respondida antes dela. */
    @Test
    void respostaTardiaNaoMudaAOperacaoJaDecidida() {
        criarOperacaoComProtocolo();
        when(central.consultar(PROTOCOLO))
                .thenAnswer(chamada -> {
                    avancarSegundos(30);
                    processarProntas();
                    return new Rejeitada(MOTIVO);
                })
                .thenReturn(new Confirmada());

        processarProntas();

        verify(central, times(2)).consultar(PROTOCOLO);
        assertThat(lerOperacao().situacao().status()).isEqualTo(StatusOperacao.CONFIRMADA);
        assertThat(lerTiposDosEventos()).containsExactly(
                OPERACAO_SOLICITADA, PROTOCOLO_RECEBIDO, TipoEvento.CONFIRMADA, CONTA_ATUALIZADA);
        assertThat(banco.contarReservas()).isEqualTo(1);
    }

    // --- falhas

    @Test
    void falhaTemporariaSeRecuperaSozinha() {
        when(central.registrar(any())).thenReturn(falhaNoRegistro(INDISPONIBILIDADE), new Aceito(PROTOCOLO));
        criarOperacao(CHAVE, "P01");

        processarProntas();
        assertProntaSomenteDaquiA(1);
        processarProntas();

        assertThat(lerOperacao().situacao().protocolo()).contains(PROTOCOLO);
        assertThat(lerOperacao().acompanhamento().situacao()).isEqualTo(SituacaoAcompanhamento.AUTOMATICO);
    }

    @Test
    void aposCincoFalhasParaDeTentarEContinuaPendenteComAsParcelasReservadas() {
        when(central.registrar(any())).thenReturn(falhaNoRegistro(INDISPONIBILIDADE));
        criarOperacao(CHAVE, "P01", "P02");

        processarProntas();
        for (int espera : List.of(1, 2, 4, 8)) {
            assertProntaSomenteDaquiA(espera);
            processarProntas();
        }
        avancarSegundos(UMA_HORA_EM_SEGUNDOS);
        processarProntas();

        verify(central, times(5)).registrar(any());
        OperacaoPortabilidade operacao = lerOperacao();
        assertThat(operacao.situacao().status()).isEqualTo(StatusOperacao.PENDENTE);
        assertThat(operacao.acompanhamento().situacao()).isEqualTo(SituacaoAcompanhamento.FALHA_INTEGRACAO);
        assertThat(lerTiposDosEventos()).last().isEqualTo(TENTATIVAS_ESGOTADAS);
        assertThat(banco.contarReservas()).isEqualTo(2);
    }

    @Test
    void cadaFalhaFicaNaTrilhaComOSeuTipo() {
        when(central.registrar(any())).thenReturn(falhaNoRegistro(INDISPONIBILIDADE), falhaNoRegistro(TIMEOUT),
                falhaNoRegistro(RESPOSTA_INESPERADA));
        criarOperacao(CHAVE, "P01");

        processarProntas();
        avancarSegundos(1);
        processarProntas();
        avancarSegundos(2);
        processarProntas();

        assertThat(lerEventos()).flatExtracting(evento -> evento.tipoFalha().stream().toList())
                .containsExactly(INDISPONIBILIDADE, TIMEOUT, RESPOSTA_INESPERADA);
    }

    @Test
    void falhaNaConsultaNaoRepeteORegistro() {
        criarOperacaoComProtocolo();
        when(central.consultar(PROTOCOLO))
                .thenReturn(new ResultadoConsulta.Falha(TIMEOUT, "detalhe de teste"), new Confirmada());

        processarProntas();
        avancarSegundos(1);
        processarProntas();

        verify(central).registrar(any());
        verify(central, times(2)).consultar(PROTOCOLO);
        assertThat(lerOperacao().situacao().status()).isEqualTo(StatusOperacao.CONFIRMADA);
    }

    @Test
    void plataformaForaDoArPorMaisDeCincoMinutosConsultaUmaVezEPausa() {
        criarOperacaoComProtocolo();
        when(central.consultar(PROTOCOLO)).thenReturn(Pendente.semEspera());
        avancarSegundos(UMA_HORA_EM_SEGUNDOS);

        processarProntas();
        avancarSegundos(UMA_HORA_EM_SEGUNDOS);
        processarProntas();

        verify(central).consultar(PROTOCOLO);
        OperacaoPortabilidade operacao = lerOperacao();
        assertThat(operacao.situacao().status()).isEqualTo(StatusOperacao.PENDENTE);
        assertThat(operacao.acompanhamento().situacao()).isEqualTo(SituacaoAcompanhamento.EM_ANALISE_PROLONGADA);
        assertThat(lerTiposDosEventos()).last().isEqualTo(ACOMPANHAMENTO_PAUSADO);
    }

    /** Uma exceção no meio deixa a operação como uma queda do processo deixaria: tomada e sem resultado. */
    @Test
    void operacaoInterrompidaVoltaAFicarProntaDepoisDeTrintaSegundos() {
        IllegalStateException queda = new IllegalStateException("queda de teste");
        when(central.registrar(any())).thenThrow(queda).thenReturn(new Aceito(PROTOCOLO));
        criarOperacao(CHAVE, "P01");
        VersaoDaOperacao pronta = obterUnicaPronta();

        assertThatExceptionOfType(IllegalStateException.class)
                .isThrownBy(() -> processarOperacao.processar(pronta)).isSameAs(queda);

        assertProntaSomenteDaquiA(30);
        processarProntas();
        assertThat(obterChavesEnviadas()).containsExactly(CHAVE, CHAVE);
        assertThat(lerOperacao().situacao().protocolo()).contains(PROTOCOLO);
    }

    // --- concorrência

    @Test
    void execucoesSimultaneasDaMesmaOperacaoFazemUmaSoChamada() throws Exception {
        CyclicBarrier largada = new CyclicBarrier(2);
        CountDownLatch segundaTerminou = new CountDownLatch(1);
        when(central.registrar(any())).thenAnswer(chamada -> {
            // Segura a primeira até a outra desistir, para que as duas de fato se cruzem.
            assertThat(segundaTerminou.await(10, TimeUnit.SECONDS)).isTrue();
            return new Aceito(PROTOCOLO);
        });
        criarOperacao(CHAVE, "P01");
        VersaoDaOperacao pronta = obterUnicaPronta();
        Runnable execucao = () -> {
            aguardar(largada);
            processarOperacao.processar(pronta);
            segundaTerminou.countDown();
        };

        CompletableFuture<Void> primeira = CompletableFuture.runAsync(execucao);
        CompletableFuture<Void> segunda = CompletableFuture.runAsync(execucao);
        CompletableFuture.allOf(primeira, segunda).get(20, TimeUnit.SECONDS);

        verify(central).registrar(any());
        assertThat(lerTiposDosEventos()).containsExactly(OPERACAO_SOLICITADA, PROTOCOLO_RECEBIDO);
    }

    @Test
    void versaoAntigaDaOperacaoNaoEhProcessada() {
        OperacaoPortabilidade operacao = criarOperacao(CHAVE, "P01");
        VersaoDaOperacao antiga = obterUnicaPronta();
        banco.incrementarVersao(operacao.id());

        processarOperacao.processar(antiga);

        verifyNoMoreInteractions(central);
        assertThat(buscarProntas()).hasSize(1);
    }

    @Test
    void resultadoEhDescartadoSeAOperacaoMudouDuranteAChamada() {
        OperacaoPortabilidade operacao = criarOperacao(CHAVE, "P01");
        when(central.registrar(any())).thenAnswer(chamada -> {
            banco.incrementarVersao(operacao.id());
            return new Recusado(MOTIVO);
        });

        processarProntas();

        assertThat(lerOperacao().situacao().status()).isEqualTo(StatusOperacao.PENDENTE);
        assertThat(lerTiposDosEventos()).containsExactly(OPERACAO_SOLICITADA);
        assertThat(banco.contarReservas()).isEqualTo(1);
    }

    @Test
    void nenhumaTransacaoFicaAbertaDuranteAsChamadas() {
        when(central.registrar(any())).thenAnswer(chamada -> {
            assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
            return new Aceito(PROTOCOLO);
        });
        when(central.consultar(PROTOCOLO)).thenAnswer(chamada -> {
            assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
            return new Confirmada();
        });
        criarOperacao(CHAVE, "P01");

        processarProntas();
        avancarSegundos(2);
        processarProntas();

        verify(central).registrar(any());
        verify(central).consultar(PROTOCOLO);
    }

    // --- fila

    @Test
    void asProntasVemDaMaisAtrasadaEAteAQuantidadePedida() {
        OperacaoPortabilidade primeira = criarOperacao(CHAVE, "P01");
        avancarSegundos(1);
        criarOperacao(OUTRA_CHAVE, "P02");

        assertThat(fila.buscarProntas(relogio.instant(), 2)).hasSize(2);
        assertThat(fila.buscarProntas(relogio.instant(), 1))
                .extracting(VersaoDaOperacao::id).containsExactly(primeira.id());
    }

    @Test
    void gravarForaDeUmaTransacaoEhRecusado() {
        OperacaoPortabilidade operacao = criarOperacao(CHAVE, "P01");

        assertThatExceptionOfType(IllegalTransactionStateException.class)
                .isThrownBy(() -> fila.atualizar(operacao, 0));
    }

    @Test
    void operacaoLidaAntesDeOutraGravacaoNaoVoltaAtras(@Autowired TransactionTemplate transacao) {
        criarOperacaoComProtocolo();
        VersaoDaOperacao lida = obterUnicaPronta();
        OperacaoPortabilidade desatualizada =
                transacao.execute(emAndamento -> fila.buscarNaVersao(lida).orElseThrow());
        when(central.consultar(PROTOCOLO)).thenReturn(new Confirmada());
        processarProntas();

        assertThatExceptionOfType(OptimisticLockingFailureException.class).isThrownBy(() ->
                transacao.executeWithoutResult(emAndamento -> fila.atualizar(desatualizada, lida.versao())));

        assertThat(lerOperacao().situacao().status()).isEqualTo(StatusOperacao.CONFIRMADA);
    }

    @Test
    void aPoliticaConfiguradaEhAPadrao(@Autowired PoliticaAcompanhamento configurada) {
        assertThat(configurada).isEqualTo(PoliticaAcompanhamento.padrao());
    }

    /** Deixa o relógio no instante em que a operação fica pronta. */
    private void assertProntaSomenteDaquiA(long segundos) {
        avancarSegundos(segundos - 1);
        assertThat(buscarProntas()).isEmpty();
        avancarSegundos(1);
        assertThat(buscarProntas()).hasSize(1);
    }

    private void assertRejeitadaComParcelasLiberadas() {
        OperacaoPortabilidade operacao = lerOperacao();
        assertThat(operacao.situacao().status()).isEqualTo(StatusOperacao.REJEITADA);
        assertThat(operacao.situacao().motivoRejeicao()).isEqualTo(MOTIVO.texto());
        assertThat(operacao.situacao().contaVigenteDesde()).isEmpty();
        assertThat(lerTiposDosEventos()).contains(TipoEvento.REJEITADA).doesNotContain(CONTA_ATUALIZADA);
        assertThat(lerEventos()).extracting(EventoOperacao::detalhe).last().isEqualTo(MOTIVO.texto());
        assertThat(banco.contarReservas()).isZero();
    }

    private List<UUID> obterChavesEnviadas() {
        ArgumentCaptor<PedidoPortabilidade> pedidos = ArgumentCaptor.forClass(PedidoPortabilidade.class);
        verify(central, times(2)).registrar(pedidos.capture());
        return pedidos.getAllValues().stream().map(PedidoPortabilidade::chaveIdempotencia).toList();
    }

    private static ResultadoRegistro falhaNoRegistro(TipoFalha tipo) {
        return new ResultadoRegistro.Falha(tipo, "detalhe de teste");
    }

    private static void aguardar(CyclicBarrier barreira) {
        try {
            barreira.await(10, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
