package br.com.portabilidade.infra.persistencia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.portabilidade.aplicacao.ProcessarOperacao;
import br.com.portabilidade.aplicacao.porta.CentralConvenios;
import br.com.portabilidade.aplicacao.porta.FilaDeOperacoes;
import br.com.portabilidade.aplicacao.porta.Operacoes;
import br.com.portabilidade.aplicacao.porta.ResultadoRegistro.Recusado;
import br.com.portabilidade.aplicacao.porta.VersaoDaOperacao;
import br.com.portabilidade.config.ChaveDeTeste;
import br.com.portabilidade.dominio.operacao.ContaRecebimento;
import br.com.portabilidade.dominio.operacao.MotivoRejeicao;
import br.com.portabilidade.dominio.operacao.OperacaoPortabilidade;
import br.com.portabilidade.dominio.operacao.ParcelaDaOperacao;
import br.com.portabilidade.dominio.operacao.SolicitacaoPortabilidade;
import br.com.portabilidade.dominio.operacao.StatusOperacao;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** Operação sem evento não pode existir (RN-07). Sem transação por teste, que esconderia a falta do desfazer. */
@SpringBootTest
@ContextConfiguration(initializers = ChaveDeTeste.class)
class FalhaAoGravarEventoTest {

    // Antes do relógio real, usado aqui: a operação já nasce pronta para ser processada.
    private static final Instant NO_PASSADO = Instant.parse("2020-01-10T15:00:00Z");

    @MockitoBean
    private EventoOperacaoRepository eventos;

    @MockitoBean
    private CentralConvenios central;

    @Autowired
    private Operacoes operacoes;

    @Test
    void falhaAoGravarOEventoDesfazTudo(@Autowired JdbcTemplate jdbc) {
        BancoDeTeste banco = new BancoDeTeste(jdbc);
        banco.limpar();
        when(eventos.save(any())).thenThrow(new IllegalStateException("falha de teste"));

        assertThatIllegalStateException().isThrownBy(() -> operacoes.registrar(operacao()));

        verify(eventos).save(any());
        assertThat(banco.contarOperacoes()).isZero();
        assertThat(banco.contarParcelasDeOperacoes()).isZero();
        assertThat(banco.contarReservas()).isZero();
    }

    @Test
    void falhaAoGravarOEventoDaRejeicaoDesfazOEstadoEMantemAReserva(@Autowired JdbcTemplate jdbc,
            @Autowired ProcessarOperacao processarOperacao, @Autowired FilaDeOperacoes fila) {
        BancoDeTeste banco = new BancoDeTeste(jdbc);
        banco.limpar();
        OperacaoPortabilidade operacao = operacao();
        operacoes.registrar(operacao);
        when(central.registrar(any())).thenReturn(new Recusado(MotivoRejeicao.naoInformado()));
        when(eventos.save(any())).thenThrow(new IllegalStateException("falha de teste"));
        VersaoDaOperacao pronta = fila.buscarProntas(NO_PASSADO, 1).get(0);

        assertThatIllegalStateException().isThrownBy(() -> processarOperacao.processar(pronta));

        OperacaoPortabilidade lida = operacoes.buscarPelaChave(operacao.solicitacao().chaveIdempotencia())
                .orElseThrow().operacao();
        assertThat(lida.situacao().status()).isEqualTo(StatusOperacao.PENDENTE);
        assertThat(banco.contarReservas()).isEqualTo(1);
    }

    private static OperacaoPortabilidade operacao() {
        ParcelaDaOperacao parcela = new ParcelaDaOperacao("P01", "CONV-A", new BigDecimal("150.50"),
                LocalDate.parse("2030-02-05"));
        SolicitacaoPortabilidade solicitacao = new SolicitacaoPortabilidade(UUID.randomUUID(), "impressao-de-teste",
                "BENEF-001", "CREDORA-DEMO", List.of(parcela), new ContaRecebimento("001", "0001", "98765-4"));
        return OperacaoPortabilidade.solicitar(solicitacao, NO_PASSADO);
    }
}
