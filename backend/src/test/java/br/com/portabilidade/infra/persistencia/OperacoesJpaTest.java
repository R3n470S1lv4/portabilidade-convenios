package br.com.portabilidade.infra.persistencia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import br.com.portabilidade.aplicacao.porta.OperacaoComEventos;
import br.com.portabilidade.aplicacao.porta.Operacoes;
import br.com.portabilidade.aplicacao.porta.RegistroDuplicadoException;
import br.com.portabilidade.config.ChaveDeTeste;
import br.com.portabilidade.dominio.operacao.ContaRecebimento;
import br.com.portabilidade.dominio.operacao.OperacaoPortabilidade;
import br.com.portabilidade.dominio.operacao.ParcelaDaOperacao;
import br.com.portabilidade.dominio.operacao.SolicitacaoPortabilidade;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ContextConfiguration;

/** Sem transação por teste, porque ela esconderia o que foi ou não desfeito. */
@SpringBootTest
@ContextConfiguration(initializers = ChaveDeTeste.class)
class OperacoesJpaTest {

    private static final Instant AGORA = Instant.parse("2030-01-10T15:00:00.123456Z");
    private static final String BENEFICIARIO = "BENEF-001";
    private static final UUID CHAVE = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID OUTRA_CHAVE = UUID.fromString("00000000-0000-0000-0000-000000000002");

    @Autowired
    private Operacoes operacoes;

    private BancoDeTeste banco;

    @BeforeEach
    void limparBanco(@Autowired JdbcTemplate jdbc) {
        banco = new BancoDeTeste(jdbc);
        banco.limpar();
    }

    @Test
    void operacaoGravadaEhDevolvidaIgual() {
        OperacaoPortabilidade gravada = operacao(CHAVE, "P02", "P01");

        operacoes.registrar(gravada);

        OperacaoComEventos lida = operacoes.buscarPelaChave(CHAVE).orElseThrow();
        assertThat(lida.operacao()).usingRecursiveComparison().ignoringFields("eventosNovos").isEqualTo(gravada);
        assertThat(lida.operacao().eventosNovos()).isEmpty();
        assertThat(lida.eventos()).usingRecursiveComparison().isEqualTo(gravada.eventosNovos());
    }

    @Test
    void chaveDesconhecidaNaoEncontraOperacao() {
        operacoes.registrar(operacao(CHAVE, "P01"));

        assertThat(operacoes.buscarPelaChave(OUTRA_CHAVE)).isEmpty();
    }

    @Test
    void asParcelasFicamReservadasParaAOperacao() {
        OperacaoPortabilidade gravada = operacao(CHAVE, "P01", "P02");

        operacoes.registrar(gravada);

        assertThat(banco.contarReservas()).isEqualTo(2);
        assertThat(banco.obterOperacaoDaReserva(BENEFICIARIO, "P01")).isEqualTo(gravada.id());
        assertThat(banco.obterOperacaoDaReserva(BENEFICIARIO, "P02")).isEqualTo(gravada.id());
    }

    @Test
    void reservaExistenteNuncaEhSobrescritaEASegundaGravacaoEhTodaDesfeita() {
        OperacaoPortabilidade primeira = operacao(CHAVE, "P02");
        operacoes.registrar(primeira);

        assertThatExceptionOfType(RegistroDuplicadoException.class)
                .isThrownBy(() -> operacoes.registrar(operacao(OUTRA_CHAVE, "P01", "P02")));

        assertThat(banco.obterOperacaoDaReserva(BENEFICIARIO, "P02")).isEqualTo(primeira.id());
        assertSoUmaOperacaoDeUmaParcela();
    }

    @Test
    void chaveRepetidaEhRecusadaSemAlterarAOriginal() {
        OperacaoPortabilidade primeira = operacao(CHAVE, "P01");
        operacoes.registrar(primeira);

        assertThatExceptionOfType(RegistroDuplicadoException.class)
                .isThrownBy(() -> operacoes.registrar(operacao(CHAVE, "P02")));

        assertThat(operacoes.buscarPelaChave(CHAVE).orElseThrow().operacao().id()).isEqualTo(primeira.id());
        assertSoUmaOperacaoDeUmaParcela();
    }

    @Test
    void aMesmaParcelaDeOutroBeneficiarioNaoColide() {
        operacoes.registrar(operacao(CHAVE, "P01"));

        operacoes.registrar(operacaoDe("BENEF-002", OUTRA_CHAVE, "P01"));

        assertThat(banco.contarOperacoes()).isEqualTo(2);
    }

    @Test
    void outraViolacaoDoBancoNaoEhConfundidaComDuplicidade() {
        String longoDemais = "B".repeat(51);

        assertThatExceptionOfType(DataIntegrityViolationException.class)
                .isThrownBy(() -> operacoes.registrar(operacaoDe(longoDemais, CHAVE, "P01")));

        assertThat(banco.contarOperacoes()).isZero();
    }

    private void assertSoUmaOperacaoDeUmaParcela() {
        assertThat(banco.contarOperacoes()).isEqualTo(1);
        assertThat(banco.contarParcelasDeOperacoes()).isEqualTo(1);
        assertThat(banco.contarReservas()).isEqualTo(1);
        assertThat(banco.contarEventos()).isEqualTo(1);
    }

    private static OperacaoPortabilidade operacao(UUID chave, String... parcelaIds) {
        return operacaoDe(BENEFICIARIO, chave, parcelaIds);
    }

    private static OperacaoPortabilidade operacaoDe(String beneficiarioId, UUID chave, String... parcelaIds) {
        List<ParcelaDaOperacao> parcelas = Stream.of(parcelaIds).map(OperacoesJpaTest::parcela).toList();
        ContaRecebimento conta = new ContaRecebimento("001", "0001", "98765-4");
        SolicitacaoPortabilidade solicitacao = new SolicitacaoPortabilidade(chave, "impressao-de-teste",
                beneficiarioId, "CREDORA-DEMO", parcelas, conta);
        return OperacaoPortabilidade.solicitar(solicitacao, AGORA);
    }

    private static ParcelaDaOperacao parcela(String parcelaId) {
        return new ParcelaDaOperacao(parcelaId, "CONV-A", new BigDecimal("150.50"), LocalDate.parse("2030-02-05"));
    }
}
