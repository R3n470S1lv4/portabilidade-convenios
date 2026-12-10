package br.com.portabilidade.dominio.operacao;

import static br.com.portabilidade.dominio.operacao.SituacaoAcompanhamento.AUTOMATICO;
import static br.com.portabilidade.dominio.operacao.SituacaoAcompanhamento.EM_ANALISE_PROLONGADA;
import static br.com.portabilidade.dominio.operacao.SituacaoAcompanhamento.ENCERRADO;
import static br.com.portabilidade.dominio.operacao.SituacaoAcompanhamento.FALHA_INTEGRACAO;
import static br.com.portabilidade.dominio.operacao.SituacaoAcompanhamento.NOVA_TENTATIVA;
import static br.com.portabilidade.dominio.operacao.StatusOperacao.CONFIRMADA;
import static br.com.portabilidade.dominio.operacao.StatusOperacao.PENDENTE;
import static br.com.portabilidade.dominio.operacao.StatusOperacao.REJEITADA;
import static br.com.portabilidade.dominio.operacao.TipoFalha.INDISPONIBILIDADE;
import static br.com.portabilidade.dominio.operacao.TipoFalha.RECUSA_TECNICA;
import static br.com.portabilidade.dominio.operacao.TipoFalha.TIMEOUT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

/** Cada teste parte de uma operação reconstruída, sem eventos: os eventos conferidos são só os da mudança. */
class EstadosDaOperacaoTest {

    private static final Instant CRIACAO = Instant.parse("2030-01-10T15:00:00Z");
    private static final Instant AGORA = CRIACAO.plusSeconds(10);
    private static final Instant MAIS_TARDE = AGORA.plusSeconds(60);
    private static final Instant CINCO_MINUTOS_DEPOIS = AGORA.plus(Duration.ofMinutes(5));
    private static final PoliticaAcompanhamento POLITICA = PoliticaAcompanhamento.padrao();
    private static final String PROTOCOLO = "PROT-1";
    private static final String DETALHE = "HTTP 503";
    private static final Duration SEM_ESPERA_PEDIDA = Duration.ZERO;
    private static final MotivoRejeicao MOTIVO = MotivoRejeicao.informado("Margem insuficiente");

    @Nested
    class RegistrarProtocolo {

        @Test
        void guardaOProtocoloEComecaOAcompanhamento() {
            OperacaoPortabilidade operacao = semProtocolo();

            operacao.registrarProtocolo(PROTOCOLO, POLITICA, AGORA);

            assertThat(operacao.situacao().status()).isEqualTo(PENDENTE);
            assertThat(operacao.situacao().protocolo()).contains(PROTOCOLO);
            Acompanhamento acompanhamento = operacao.acompanhamento();
            assertThat(acompanhamento.situacao()).isEqualTo(AUTOMATICO);
            assertThat(acompanhamento.desde()).isEqualTo(AGORA);
            assertThat(acompanhamento.proximaExecucaoEm()).contains(AGORA.plusSeconds(2));
            assertThat(acompanhamento.ultimaTentativaEm()).contains(AGORA);
            EventoOperacao evento = obterUnicoEvento(operacao);
            assertThat(evento.tipo()).isEqualTo(TipoEvento.PROTOCOLO_RECEBIDO);
            assertThat(evento.ocorridoEm()).isEqualTo(AGORA);
            assertThat(evento.detalhe()).contains(PROTOCOLO);
            assertThat(evento.statusNovo()).isEmpty();
        }

        @Test
        void zeraOsContadores() {
            OperacaoPortabilidade operacao = semProtocolo();
            registrarFalha(operacao, TIMEOUT, AGORA);
            registrarAindaPendente(operacao, AGORA);
            registrarFalha(operacao, TIMEOUT, AGORA);

            operacao.registrarProtocolo(PROTOCOLO, POLITICA, MAIS_TARDE);

            assertThat(operacao.acompanhamento().falhasConsecutivas()).isZero();
            assertThat(operacao.acompanhamento().consultasPendentes()).isZero();
        }

        @Test
        void naNovaTentativaVoltaAoAutomatico() {
            OperacaoPortabilidade operacao = semProtocolo();
            registrarFalha(operacao, RECUSA_TECNICA, AGORA);
            operacao.tentarNovamente(AGORA);

            operacao.registrarProtocolo(PROTOCOLO, POLITICA, MAIS_TARDE);

            assertThat(operacao.acompanhamento().situacao()).isEqualTo(AUTOMATICO);
        }

        @Test
        void reativaOAcompanhamentoParadoPorFalha() {
            OperacaoPortabilidade operacao = semProtocolo();
            registrarFalha(operacao, RECUSA_TECNICA, AGORA);

            operacao.registrarProtocolo(PROTOCOLO, POLITICA, MAIS_TARDE);

            assertThat(operacao.acompanhamento().situacao()).isEqualTo(AUTOMATICO);
            assertThat(operacao.acompanhamento().falhasConsecutivas()).isZero();
            validarProximaExecucao(operacao, MAIS_TARDE.plusSeconds(2));
            assertThat(tiposDosEventos(operacao))
                    .containsExactly(TipoEvento.FALHA_INTEGRACAO, TipoEvento.PROTOCOLO_RECEBIDO);
        }

        @Test
        void oSegundoProtocoloEhIgnorado() {
            OperacaoPortabilidade operacao = comProtocolo();
            Acompanhamento antes = operacao.acompanhamento();

            operacao.registrarProtocolo("PROT-2", POLITICA, MAIS_TARDE);

            assertThat(operacao.situacao().protocolo()).contains(PROTOCOLO);
            assertThat(operacao.acompanhamento()).isSameAs(antes);
            assertThat(operacao.eventosNovos()).isEmpty();
        }

        @Test
        void protocoloEmBrancoEhRecusadoSemMudarNada() {
            OperacaoPortabilidade operacao = semProtocolo();

            assertThatExceptionOfType(SituacaoOperacaoInvalidaException.class)
                    .isThrownBy(() -> operacao.registrarProtocolo(" ", POLITICA, AGORA))
                    .withMessageContaining("protocolo");

            assertThat(operacao.situacao().protocolo()).isEmpty();
            assertThat(operacao.eventosNovos()).isEmpty();
        }
    }

    @Nested
    class RegistrarAindaPendente {

        @Test
        void aEsperaCresceAteTrintaSegundosSemGerarEventos() {
            OperacaoPortabilidade operacao = comProtocolo();

            for (int segundos : List.of(2, 4, 8, 16, 30, 30)) {
                registrarAindaPendente(operacao, MAIS_TARDE);
                validarProximaExecucao(operacao, MAIS_TARDE.plusSeconds(segundos));
            }

            assertThat(operacao.acompanhamento().consultasPendentes()).isEqualTo(6);
            assertThat(operacao.acompanhamento().ultimaTentativaEm()).contains(MAIS_TARDE);
            assertThat(operacao.eventosNovos()).isEmpty();
        }

        @Test
        void naoContaComoFalhaEZeraAsAnteriores() {
            OperacaoPortabilidade operacao = comProtocolo();
            registrarFalha(operacao, TIMEOUT, AGORA);

            registrarAindaPendente(operacao, AGORA);

            assertThat(operacao.acompanhamento().falhasConsecutivas()).isZero();
        }

        @Test
        void aEsperaPedidaPelaCentralEhRespeitada() {
            OperacaoPortabilidade operacao = comProtocolo();

            operacao.registrarAindaPendente(Duration.ofSeconds(45), POLITICA, AGORA);

            validarProximaExecucao(operacao, AGORA.plusSeconds(45));
        }

        @Test
        void aConsultaComEsperaPedidaTambemContaParaAEsperaCrescente() {
            OperacaoPortabilidade operacao = comProtocolo();
            operacao.registrarAindaPendente(Duration.ofSeconds(1), POLITICA, AGORA);

            registrarAindaPendente(operacao, AGORA);

            validarProximaExecucao(operacao, AGORA.plusSeconds(4));
        }

        @Test
        void antesDeCincoMinutosContinuaAutomatico() {
            OperacaoPortabilidade operacao = comProtocolo();

            registrarAindaPendente(operacao, CINCO_MINUTOS_DEPOIS.minusMillis(1));

            assertThat(operacao.acompanhamento().situacao()).isEqualTo(AUTOMATICO);
        }

        @Test
        void aEsperaPedidaPelaCentralEhLimitadaAUmMinuto() {
            OperacaoPortabilidade operacao = comProtocolo();

            operacao.registrarAindaPendente(Duration.ofSeconds(60), POLITICA, AGORA);
            validarProximaExecucao(operacao, AGORA.plusSeconds(60));

            operacao.registrarAindaPendente(Duration.ofSeconds(Integer.MAX_VALUE), POLITICA, AGORA);
            validarProximaExecucao(operacao, AGORA.plusSeconds(60));
        }

        @Test
        void aosCincoMinutosPausaMesmoComEsperaPedida() {
            OperacaoPortabilidade operacao = comProtocolo();

            operacao.registrarAindaPendente(Duration.ofSeconds(45), POLITICA, CINCO_MINUTOS_DEPOIS);

            assertThat(operacao.situacao().status()).isEqualTo(PENDENTE);
            assertThat(operacao.acompanhamento().situacao()).isEqualTo(EM_ANALISE_PROLONGADA);
            assertThat(operacao.acompanhamento().proximaExecucaoEm()).isEmpty();
            assertThat(operacao.acompanhamento().ultimaTentativaEm()).contains(CINCO_MINUTOS_DEPOIS);
            assertThat(tiposDosEventos(operacao)).containsExactly(TipoEvento.ACOMPANHAMENTO_PAUSADO);
        }

        @Test
        void naNovaTentativaOAcompanhamentoRecomeca() {
            OperacaoPortabilidade operacao = emAnaliseProlongada();
            operacao.tentarNovamente(CINCO_MINUTOS_DEPOIS);
            Instant recomeco = CINCO_MINUTOS_DEPOIS.plusSeconds(1);

            registrarAindaPendente(operacao, recomeco);

            assertThat(operacao.acompanhamento().situacao()).isEqualTo(AUTOMATICO);
            assertThat(operacao.acompanhamento().desde()).isEqualTo(recomeco);
            validarProximaExecucao(operacao, recomeco.plusSeconds(2));
        }

        @ParameterizedTest
        @EnumSource(value = SituacaoAcompanhamento.class, names = {"FALHA_INTEGRACAO", "EM_ANALISE_PROLONGADA"})
        void respostaTardiaNaoReativaOAcompanhamentoParado(SituacaoAcompanhamento parada) {
            OperacaoPortabilidade operacao = parada(parada);

            registrarAindaPendente(operacao, MAIS_TARDE);

            validarRespostaSemProximaExecucao(operacao, parada);
            assertThat(operacao.eventosNovos()).isEmpty();
        }
    }

    @Nested
    class RegistrarFalha {

        @Test
        void aEsperaCresceEParaNaQuintaFalhaSemMudarOStatus() {
            OperacaoPortabilidade operacao = comProtocolo();

            for (int segundos : List.of(1, 2, 4, 8)) {
                registrarFalha(operacao, INDISPONIBILIDADE, AGORA);
                assertThat(operacao.acompanhamento().situacao()).isEqualTo(AUTOMATICO);
                validarProximaExecucao(operacao, AGORA.plusSeconds(segundos));
            }
            registrarFalha(operacao, INDISPONIBILIDADE, MAIS_TARDE);

            assertThat(operacao.situacao().status()).isEqualTo(PENDENTE);
            assertThat(operacao.acompanhamento().falhasConsecutivas()).isEqualTo(5);
            validarRespostaSemProximaExecucao(operacao, FALHA_INTEGRACAO);
            assertThat(tiposDosEventos(operacao)).containsExactly(TipoEvento.FALHA_INTEGRACAO,
                    TipoEvento.FALHA_INTEGRACAO, TipoEvento.FALHA_INTEGRACAO, TipoEvento.FALHA_INTEGRACAO,
                    TipoEvento.FALHA_INTEGRACAO, TipoEvento.TENTATIVAS_ESGOTADAS);
        }

        @Test
        void oEventoTrazOTipoEODetalhe() {
            OperacaoPortabilidade operacao = comProtocolo();

            registrarFalha(operacao, TIMEOUT, AGORA);

            EventoOperacao evento = obterUnicoEvento(operacao);
            assertThat(evento.tipo()).isEqualTo(TipoEvento.FALHA_INTEGRACAO);
            assertThat(evento.tipoFalha()).contains(TIMEOUT);
            assertThat(evento.detalhe()).contains(DETALHE);
            assertThat(evento.ocorridoEm()).isEqualTo(AGORA);
            assertThat(evento.statusNovo()).isEmpty();
        }

        @Test
        void naoZeraAsConsultasPendentes() {
            OperacaoPortabilidade operacao = comProtocolo();
            registrarAindaPendente(operacao, AGORA);

            registrarFalha(operacao, TIMEOUT, AGORA);

            assertThat(operacao.acompanhamento().consultasPendentes()).isEqualTo(1);
        }

        @Test
        void recusaTecnicaParaNaPrimeira() {
            OperacaoPortabilidade operacao = semProtocolo();

            registrarFalha(operacao, RECUSA_TECNICA, MAIS_TARDE);

            assertThat(operacao.situacao().status()).isEqualTo(PENDENTE);
            validarRespostaSemProximaExecucao(operacao, FALHA_INTEGRACAO);
            assertThat(tiposDosEventos(operacao)).containsExactly(TipoEvento.FALHA_INTEGRACAO);
        }

        @Test
        void naNovaTentativaParaNaPrimeira() {
            OperacaoPortabilidade operacao = emNovaTentativa();

            registrarFalha(operacao, INDISPONIBILIDADE, MAIS_TARDE);

            assertThat(operacao.situacao().status()).isEqualTo(PENDENTE);
            validarRespostaSemProximaExecucao(operacao, FALHA_INTEGRACAO);
            assertThat(tiposDosEventos(operacao)).containsExactly(TipoEvento.FALHA_INTEGRACAO);
        }

        @ParameterizedTest
        @EnumSource(value = SituacaoAcompanhamento.class, names = {"FALHA_INTEGRACAO", "EM_ANALISE_PROLONGADA"})
        void falhaTardiaNaoReativaOAcompanhamentoParado(SituacaoAcompanhamento parada) {
            OperacaoPortabilidade operacao = parada(parada);
            int falhasAntes = operacao.acompanhamento().falhasConsecutivas();

            registrarFalha(operacao, INDISPONIBILIDADE, MAIS_TARDE);

            validarRespostaSemProximaExecucao(operacao, parada);
            assertThat(operacao.acompanhamento().falhasConsecutivas()).isEqualTo(falhasAntes);
            assertThat(tiposDosEventos(operacao)).containsExactly(TipoEvento.FALHA_INTEGRACAO);
        }

        @Test
        void falhaTardiaDepoisDeEsgotadasNaoRepeteOAviso() {
            OperacaoPortabilidade operacao = comTentativasEsgotadas();

            registrarFalha(operacao, INDISPONIBILIDADE, MAIS_TARDE);

            assertThat(tiposDosEventos(operacao)).containsExactly(TipoEvento.FALHA_INTEGRACAO);
        }
    }

    @Nested
    class Confirmar {

        @Test
        void encerraEAtualizaAConta() {
            OperacaoPortabilidade operacao = comProtocolo();

            operacao.confirmar(MAIS_TARDE);

            assertThat(operacao.situacao().status()).isEqualTo(CONFIRMADA);
            assertThat(operacao.situacao().protocolo()).contains(PROTOCOLO);
            assertThat(operacao.situacao().contaVigenteDesde()).contains(MAIS_TARDE);
            validarRespostaSemProximaExecucao(operacao, ENCERRADO);
            assertThat(tiposDosEventos(operacao))
                    .containsExactly(TipoEvento.CONFIRMADA, TipoEvento.CONTA_ATUALIZADA);
            validarMudancaDeStatus(operacao.eventosNovos().get(0), CONFIRMADA);
        }

        @Test
        void exigeProtocolo() {
            OperacaoPortabilidade operacao = semProtocolo();

            assertThatExceptionOfType(OperacaoSemProtocoloException.class)
                    .isThrownBy(() -> operacao.confirmar(AGORA));

            assertThat(operacao.situacao().status()).isEqualTo(PENDENTE);
            assertThat(operacao.acompanhamento().situacao()).isEqualTo(AUTOMATICO);
            assertThat(operacao.eventosNovos()).isEmpty();
        }

        @ParameterizedTest
        @EnumSource(value = SituacaoAcompanhamento.class, names = {"FALHA_INTEGRACAO", "EM_ANALISE_PROLONGADA"})
        void valeMesmoComOAcompanhamentoParado(SituacaoAcompanhamento parada) {
            OperacaoPortabilidade operacao = parada(parada);

            operacao.confirmar(MAIS_TARDE);

            assertThat(operacao.situacao().status()).isEqualTo(CONFIRMADA);
        }
    }

    @Nested
    class Rejeitar {

        @Test
        void encerraEGuardaOMotivo() {
            OperacaoPortabilidade operacao = comProtocolo();

            operacao.rejeitar(MOTIVO, MAIS_TARDE);

            assertThat(operacao.situacao().status()).isEqualTo(REJEITADA);
            assertThat(operacao.situacao().protocolo()).contains(PROTOCOLO);
            assertThat(operacao.situacao().motivoRejeicao()).contains("Margem insuficiente");
            assertThat(operacao.situacao().contaVigenteDesde()).isEmpty();
            validarRespostaSemProximaExecucao(operacao, ENCERRADO);
            EventoOperacao evento = obterUnicoEvento(operacao);
            assertThat(evento.tipo()).isEqualTo(TipoEvento.REJEITADA);
            assertThat(evento.detalhe()).contains("Margem insuficiente");
            validarMudancaDeStatus(evento, REJEITADA);
        }

        @Test
        void semMotivoOEventoDizQueNaoFoiInformado() {
            OperacaoPortabilidade operacao = comProtocolo();

            operacao.rejeitar(MotivoRejeicao.naoInformado(), MAIS_TARDE);

            assertThat(operacao.situacao().motivoRejeicao()).isEmpty();
            assertThat(obterUnicoEvento(operacao).detalhe()).contains("Motivo não informado");
        }

        @Test
        void ehPermitidoSemProtocolo() {
            OperacaoPortabilidade operacao = semProtocolo();

            operacao.rejeitar(MOTIVO, AGORA);

            assertThat(operacao.situacao().status()).isEqualTo(REJEITADA);
            assertThat(operacao.situacao().protocolo()).isEmpty();
        }
    }

    @Nested
    class TentarNovamente {

        @ParameterizedTest
        @EnumSource(value = SituacaoAcompanhamento.class, names = {"FALHA_INTEGRACAO", "EM_ANALISE_PROLONGADA"})
        void reativaOAcompanhamentoParado(SituacaoAcompanhamento parada) {
            OperacaoPortabilidade operacao = parada(parada);
            Acompanhamento antes = operacao.acompanhamento();

            operacao.tentarNovamente(MAIS_TARDE);

            assertThat(operacao.situacao().status()).isEqualTo(PENDENTE);
            assertThat(operacao.acompanhamento().situacao()).isEqualTo(NOVA_TENTATIVA);
            assertThat(operacao.acompanhamento().falhasConsecutivas()).isZero();
            assertThat(operacao.acompanhamento().ultimaTentativaEm()).isEqualTo(antes.ultimaTentativaEm());
            validarProximaExecucao(operacao, MAIS_TARDE);
            EventoOperacao evento = obterUnicoEvento(operacao);
            assertThat(evento.tipo()).isEqualTo(TipoEvento.NOVA_TENTATIVA);
            assertThat(evento.ocorridoEm()).isEqualTo(MAIS_TARDE);
        }

        @Test
        void aSegundaVezNaoFazNada() {
            OperacaoPortabilidade operacao = emNovaTentativa();
            Acompanhamento antes = operacao.acompanhamento();

            operacao.tentarNovamente(MAIS_TARDE);

            assertThat(operacao.acompanhamento()).isSameAs(antes);
            assertThat(operacao.eventosNovos()).isEmpty();
        }

        @Test
        void noAutomaticoNaoFazNada() {
            OperacaoPortabilidade operacao = comProtocolo();
            Acompanhamento antes = operacao.acompanhamento();

            operacao.tentarNovamente(MAIS_TARDE);

            assertThat(operacao.acompanhamento()).isSameAs(antes);
            assertThat(operacao.eventosNovos()).isEmpty();
        }

        @ParameterizedTest
        @EnumSource(value = StatusOperacao.class, names = {"CONFIRMADA", "REJEITADA"})
        void emEstadoFinalEhErro(StatusOperacao estadoFinal) {
            OperacaoPortabilidade operacao = finalizada(estadoFinal);

            assertThatExceptionOfType(OperacaoFinalizadaException.class)
                    .isThrownBy(() -> operacao.tentarNovamente(MAIS_TARDE));

            assertThat(operacao.acompanhamento().situacao()).isEqualTo(ENCERRADO);
            assertThat(operacao.eventosNovos()).isEmpty();
        }
    }

    @Nested
    class EstadoFinal {

        @ParameterizedTest(name = "{0}: {1}")
        @MethodSource("br.com.portabilidade.dominio.operacao.EstadosDaOperacaoTest#respostasEmCadaEstadoFinal")
        void naoMudaComOutraRespostaDaCentral(StatusOperacao estadoFinal, String resposta,
                Consumer<OperacaoPortabilidade> registrarResposta) {
            OperacaoPortabilidade operacao = finalizada(estadoFinal);
            SituacaoOperacao situacaoAntes = operacao.situacao();
            Acompanhamento acompanhamentoAntes = operacao.acompanhamento();

            registrarResposta.accept(operacao);

            assertThat(operacao.situacao()).isSameAs(situacaoAntes);
            assertThat(operacao.acompanhamento()).isSameAs(acompanhamentoAntes);
            assertThat(operacao.eventosNovos()).isEmpty();
        }

        @Test
        void aRejeitadaSemProtocoloTambemNaoMuda() {
            OperacaoPortabilidade operacao = semProtocolo();
            operacao.rejeitar(MOTIVO, AGORA);

            operacao.registrarProtocolo(PROTOCOLO, POLITICA, MAIS_TARDE);
            operacao.confirmar(MAIS_TARDE);

            assertThat(operacao.situacao().status()).isEqualTo(REJEITADA);
            assertThat(operacao.situacao().protocolo()).isEmpty();
            assertThat(tiposDosEventos(operacao)).containsExactly(TipoEvento.REJEITADA);
        }
    }

    @Test
    void osEventosDeTodaAHistoriaFicamNoAgregadoEmOrdem() {
        OperacaoPortabilidade operacao = OperacaoPortabilidade.solicitar(solicitacao(), CRIACAO);

        operacao.registrarProtocolo(PROTOCOLO, POLITICA, AGORA);
        operacao.confirmar(MAIS_TARDE);

        assertThat(tiposDosEventos(operacao)).containsExactly(TipoEvento.OPERACAO_SOLICITADA,
                TipoEvento.PROTOCOLO_RECEBIDO, TipoEvento.CONFIRMADA, TipoEvento.CONTA_ATUALIZADA);
    }

    @Test
    void aListaDeEventosNaoPodeSerAlteradaDeFora() {
        List<EventoOperacao> eventos = OperacaoPortabilidade.solicitar(solicitacao(), CRIACAO).eventosNovos();

        assertThatExceptionOfType(UnsupportedOperationException.class).isThrownBy(eventos::clear);
    }

    @Test
    void osInstantesTemAPrecisaoDoBanco() {
        Instant comNanossegundos = Instant.parse("2030-01-10T15:00:10.123456789Z");
        Instant comMicrossegundos = Instant.parse("2030-01-10T15:00:10.123456Z");
        OperacaoPortabilidade operacao = semProtocolo();

        operacao.registrarProtocolo(PROTOCOLO, POLITICA, comNanossegundos);
        operacao.confirmar(comNanossegundos);

        assertThat(operacao.acompanhamento().desde()).isEqualTo(comMicrossegundos);
        assertThat(operacao.situacao().contaVigenteDesde()).contains(comMicrossegundos);
        assertThat(operacao.eventosNovos()).extracting(EventoOperacao::ocorridoEm).containsOnly(comMicrossegundos);
    }

    static Stream<Arguments> respostasEmCadaEstadoFinal() {
        return Stream.of(CONFIRMADA, REJEITADA).flatMap(EstadosDaOperacaoTest::respostasNoEstadoFinal);
    }

    private static Stream<Arguments> respostasNoEstadoFinal(StatusOperacao estadoFinal) {
        return Stream.of(
                resposta(estadoFinal, "protocolo",
                        operacao -> operacao.registrarProtocolo("PROT-2", POLITICA, MAIS_TARDE)),
                resposta(estadoFinal, "pendente", operacao -> registrarAindaPendente(operacao, MAIS_TARDE)),
                resposta(estadoFinal, "falha", operacao -> registrarFalha(operacao, TIMEOUT, MAIS_TARDE)),
                resposta(estadoFinal, "confirmação", operacao -> operacao.confirmar(MAIS_TARDE)),
                resposta(estadoFinal, "rejeição", operacao -> operacao.rejeitar(MOTIVO, MAIS_TARDE)));
    }

    private static Arguments resposta(StatusOperacao estadoFinal, String nome,
            Consumer<OperacaoPortabilidade> registrarResposta) {
        return Arguments.of(estadoFinal, nome, registrarResposta);
    }

    private static OperacaoPortabilidade semProtocolo() {
        return reconstruir(SituacaoOperacao.pendenteSemProtocolo(), Acompanhamento.automaticoAPartirDe(CRIACAO));
    }

    private static OperacaoPortabilidade comProtocolo() {
        OperacaoPortabilidade operacao = semProtocolo();
        operacao.registrarProtocolo(PROTOCOLO, POLITICA, AGORA);
        return semEventos(operacao);
    }

    private static OperacaoPortabilidade parada(SituacaoAcompanhamento situacao) {
        return situacao == FALHA_INTEGRACAO ? emFalha() : emAnaliseProlongada();
    }

    private static OperacaoPortabilidade emFalha() {
        OperacaoPortabilidade operacao = comProtocolo();
        registrarFalha(operacao, RECUSA_TECNICA, AGORA);
        return semEventos(operacao);
    }

    private static OperacaoPortabilidade emAnaliseProlongada() {
        OperacaoPortabilidade operacao = comProtocolo();
        registrarAindaPendente(operacao, CINCO_MINUTOS_DEPOIS);
        return semEventos(operacao);
    }

    private static OperacaoPortabilidade comTentativasEsgotadas() {
        OperacaoPortabilidade operacao = comProtocolo();
        for (int falha = 1; falha <= POLITICA.limiteDeFalhas(); falha++) {
            registrarFalha(operacao, INDISPONIBILIDADE, AGORA);
        }
        return semEventos(operacao);
    }

    private static OperacaoPortabilidade emNovaTentativa() {
        OperacaoPortabilidade operacao = emFalha();
        operacao.tentarNovamente(AGORA);
        return semEventos(operacao);
    }

    private static OperacaoPortabilidade finalizada(StatusOperacao estadoFinal) {
        OperacaoPortabilidade operacao = comProtocolo();
        if (estadoFinal == CONFIRMADA) {
            operacao.confirmar(AGORA);
        } else {
            operacao.rejeitar(MOTIVO, AGORA);
        }
        assertThat(operacao.situacao().status()).isEqualTo(estadoFinal);
        return semEventos(operacao);
    }

    /** A mesma operação, como se tivesse sido gravada e lida do banco. */
    private static OperacaoPortabilidade semEventos(OperacaoPortabilidade operacao) {
        return reconstruir(operacao.situacao(), operacao.acompanhamento());
    }

    private static OperacaoPortabilidade reconstruir(SituacaoOperacao situacao, Acompanhamento acompanhamento) {
        return OperacaoPortabilidade.reconstruir(UUID.randomUUID(), solicitacao(), CRIACAO, situacao, acompanhamento);
    }

    private static SolicitacaoPortabilidade solicitacao() {
        ParcelaDaOperacao parcela =
                new ParcelaDaOperacao("P01", "CONV-A", new BigDecimal("100.10"), LocalDate.parse("2030-03-05"));
        ContaRecebimento conta = new ContaRecebimento("001", "0001", "98765-4");
        return new SolicitacaoPortabilidade(UUID.randomUUID(), "impressao-de-teste", "BENEF-001", "CREDORA-DEMO",
                List.of(parcela), conta);
    }

    private static void registrarFalha(OperacaoPortabilidade operacao, TipoFalha tipo, Instant quando) {
        operacao.registrarFalha(tipo, DETALHE, POLITICA, quando);
    }

    private static void registrarAindaPendente(OperacaoPortabilidade operacao, Instant quando) {
        operacao.registrarAindaPendente(SEM_ESPERA_PEDIDA, POLITICA, quando);
    }

    private static void validarProximaExecucao(OperacaoPortabilidade operacao, Instant esperada) {
        assertThat(operacao.acompanhamento().proximaExecucaoEm()).contains(esperada);
    }

    /** Para respostas recebidas em MAIS_TARDE. */
    private static void validarRespostaSemProximaExecucao(OperacaoPortabilidade operacao,
            SituacaoAcompanhamento situacao) {
        assertThat(operacao.acompanhamento().situacao()).isEqualTo(situacao);
        assertThat(operacao.acompanhamento().proximaExecucaoEm()).isEmpty();
        assertThat(operacao.acompanhamento().ultimaTentativaEm()).contains(MAIS_TARDE);
    }

    private static void validarMudancaDeStatus(EventoOperacao evento, StatusOperacao novo) {
        assertThat(evento.ocorridoEm()).isEqualTo(MAIS_TARDE);
        assertThat(evento.statusAnterior()).contains(PENDENTE);
        assertThat(evento.statusNovo()).contains(novo);
    }

    private static EventoOperacao obterUnicoEvento(OperacaoPortabilidade operacao) {
        assertThat(operacao.eventosNovos()).hasSize(1);
        return operacao.eventosNovos().get(0);
    }

    private static List<TipoEvento> tiposDosEventos(OperacaoPortabilidade operacao) {
        return operacao.eventosNovos().stream().map(EventoOperacao::tipo).toList();
    }
}
