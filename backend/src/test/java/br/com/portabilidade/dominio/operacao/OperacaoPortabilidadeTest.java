package br.com.portabilidade.dominio.operacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;

class OperacaoPortabilidadeTest {

    private static final Instant AGORA = Instant.parse("2030-01-10T15:00:00.123456789Z");
    private static final Instant AGORA_EM_MICROSSEGUNDOS = Instant.parse("2030-01-10T15:00:00.123456Z");
    private static final ContaRecebimento CONTA = new ContaRecebimento("001", "0001", "98765-4");
    private static final ParcelaDaOperacao PARCELA_DE_MARCO = parcela("P01", "100.10", "2030-03-05");
    private static final ParcelaDaOperacao PARCELA_DE_FEVEREIRO = parcela("P02", "200.20", "2030-02-05");

    @Test
    void nascePendenteEProntaParaOPrimeiroEnvio() {
        OperacaoPortabilidade operacao = OperacaoPortabilidade.solicitar(solicitacaoDe(PARCELA_DE_MARCO), AGORA);

        assertThat(operacao.id()).isNotNull();
        assertThat(operacao.criadaEm()).isEqualTo(AGORA_EM_MICROSSEGUNDOS);
        assertThat(operacao.situacao().status()).isEqualTo(StatusOperacao.PENDENTE);
        assertThat(operacao.situacao().protocolo()).isEmpty();
        assertThat(operacao.situacao().motivoRejeicao()).isEmpty();
        assertThat(operacao.situacao().contaVigenteDesde()).isEmpty();
        assertThat(operacao.acompanhamento().situacao()).isEqualTo(SituacaoAcompanhamento.AUTOMATICO);
        assertThat(operacao.acompanhamento().falhasConsecutivas()).isZero();
        assertThat(operacao.acompanhamento().consultasPendentes()).isZero();
        assertThat(operacao.acompanhamento().proximaExecucaoEm()).contains(AGORA_EM_MICROSSEGUNDOS);
        assertThat(operacao.acompanhamento().ultimaTentativaEm()).isEmpty();
    }

    @Test
    void cadaOperacaoTemUmIdProprio() {
        SolicitacaoPortabilidade solicitacao = solicitacaoDe(PARCELA_DE_MARCO);

        assertThat(OperacaoPortabilidade.solicitar(solicitacao, AGORA).id())
                .isNotEqualTo(OperacaoPortabilidade.solicitar(solicitacao, AGORA).id());
    }

    @Test
    void solicitarProduzOPrimeiroEvento() {
        OperacaoPortabilidade operacao = OperacaoPortabilidade.solicitar(solicitacaoDe(PARCELA_DE_MARCO), AGORA);

        assertThat(operacao.eventosNovos()).singleElement().satisfies(evento -> {
            assertThat(evento.tipo()).isEqualTo(TipoEvento.OPERACAO_SOLICITADA);
            assertThat(evento.ocorridoEm()).isEqualTo(AGORA_EM_MICROSSEGUNDOS);
            assertThat(evento.statusAnterior()).isEmpty();
            assertThat(evento.statusNovo()).contains(StatusOperacao.PENDENTE);
            assertThat(evento.tipoFalha()).isEmpty();
            assertThat(evento.detalhe()).isEmpty();
        });
    }

    @Test
    void reconstruirNaoProduzEventos() {
        OperacaoPortabilidade operacao = OperacaoPortabilidade.reconstruir(UUID.randomUUID(),
                solicitacaoDe(PARCELA_DE_MARCO), AGORA, SituacaoOperacao.pendenteSemProtocolo(),
                Acompanhamento.automaticoAPartirDe(AGORA));

        assertThat(operacao.eventosNovos()).isEmpty();
    }

    @Test
    void valorTotalEhASomaExataDasParcelas() {
        OperacaoPortabilidade operacao = OperacaoPortabilidade.solicitar(
                solicitacaoDe(PARCELA_DE_MARCO, PARCELA_DE_FEVEREIRO), AGORA);

        assertThat(operacao.valorTotal()).isEqualTo(new BigDecimal("300.30"));
    }

    @Test
    void parcelasFicamEmOrdemDeData() {
        assertThat(solicitacaoDe(PARCELA_DE_MARCO, PARCELA_DE_FEVEREIRO).parcelas())
                .containsExactly(PARCELA_DE_FEVEREIRO, PARCELA_DE_MARCO);
    }

    @Test
    void parcelaRepetidaEhRecusada() {
        assertThatExceptionOfType(SolicitacaoPortabilidadeInvalidaException.class)
                .isThrownBy(() -> solicitacaoDe(PARCELA_DE_MARCO, parcela("P01", "1.00", "2030-04-05")))
                .withMessageContaining("duas vezes");
    }

    @ParameterizedTest
    @NullAndEmptySource
    void semParcelasEhRecusada(List<ParcelaDaOperacao> semParcelas) {
        assertThatExceptionOfType(SolicitacaoPortabilidadeInvalidaException.class)
                .isThrownBy(() -> solicitacao(semParcelas, CONTA));
    }

    @Test
    void semContaEhRecusada() {
        assertThatExceptionOfType(SolicitacaoPortabilidadeInvalidaException.class)
                .isThrownBy(() -> solicitacao(List.of(PARCELA_DE_MARCO), null));
    }

    @Test
    void soARejeitadaTemMotivoESoAConfirmadaTemContaVigente() {
        assertThatExceptionOfType(SituacaoOperacaoInvalidaException.class).isThrownBy(
                () -> SituacaoOperacao.reconstruir(StatusOperacao.CONFIRMADA, "PROT-1", "motivo", AGORA));
        assertThatExceptionOfType(SituacaoOperacaoInvalidaException.class).isThrownBy(
                () -> SituacaoOperacao.reconstruir(StatusOperacao.PENDENTE, "PROT-1", null, AGORA));
    }

    @Test
    void textoDaSolicitacaoNaoRevelaContaNemImpressao() {
        assertThat(solicitacaoDe(PARCELA_DE_MARCO).toString()).doesNotContain("98765-4", "impressao-de-teste");
    }

    private static SolicitacaoPortabilidade solicitacaoDe(ParcelaDaOperacao... parcelas) {
        return solicitacao(List.of(parcelas), CONTA);
    }

    private static SolicitacaoPortabilidade solicitacao(List<ParcelaDaOperacao> parcelas, ContaRecebimento conta) {
        return new SolicitacaoPortabilidade(UUID.randomUUID(), "impressao-de-teste", "BENEF-001", "CREDORA-DEMO",
                parcelas, conta);
    }

    private static ParcelaDaOperacao parcela(String parcelaId, String valor, String dataDesconto) {
        return new ParcelaDaOperacao(parcelaId, "CONV-A", new BigDecimal(valor), LocalDate.parse(dataDesconto));
    }
}
