package br.com.portabilidade.infra.persistencia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.portabilidade.aplicacao.porta.Operacoes;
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

    @MockitoBean
    private EventoOperacaoRepository eventos;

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

    private static OperacaoPortabilidade operacao() {
        ParcelaDaOperacao parcela = new ParcelaDaOperacao("P01", "CONV-A", new BigDecimal("150.50"),
                LocalDate.parse("2030-02-05"));
        SolicitacaoPortabilidade solicitacao = new SolicitacaoPortabilidade(UUID.randomUUID(), "impressao-de-teste",
                "BENEF-001", "CREDORA-DEMO", List.of(parcela), new ContaRecebimento("001", "0001", "98765-4"));
        return OperacaoPortabilidade.solicitar(solicitacao, Instant.parse("2030-01-10T15:00:00Z"));
    }
}
