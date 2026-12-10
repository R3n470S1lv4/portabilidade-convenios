package br.com.portabilidade.aplicacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.portabilidade.aplicacao.porta.OperacaoComEventos;
import br.com.portabilidade.dominio.operacao.OperacaoFinalizadaException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.dao.OptimisticLockingFailureException;

/** O que fazer quando outro altera a operação ao mesmo tempo. */
class TentarOperacaoNovamenteTest {

    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final OperacaoComEventos OPERACAO = new OperacaoComEventos(
            OperacaoDeTeste.nova(ID, Instant.parse("2030-01-10T15:00:00Z"), "P01"), List.of());

    private final TransacoesDaNovaTentativa transacoes = mock(TransacoesDaNovaTentativa.class);
    private final TentarOperacaoNovamente tentarOperacaoNovamente = new TentarOperacaoNovamente(transacoes);

    @Test
    void reaplicaAteTresVezes() {
        when(transacoes.marcarNovaTentativa(ID))
                .thenThrow(conflito(), conflito(), conflito())
                .thenReturn(OPERACAO);

        assertThat(tentarOperacaoNovamente.marcarNovaTentativa(ID)).isEqualTo(OPERACAO);
    }

    @Test
    void desisteDepoisDaTerceiraReaplicacao() {
        when(transacoes.marcarNovaTentativa(ID)).thenThrow(conflito());

        assertThatThrownBy(() -> tentarOperacaoNovamente.marcarNovaTentativa(ID))
                .isInstanceOf(OptimisticLockingFailureException.class);
        verify(transacoes, times(4)).marcarNovaTentativa(ID);
    }

    @Test
    void naoReaplicaOutrosErros() {
        when(transacoes.marcarNovaTentativa(ID)).thenThrow(new OperacaoFinalizadaException("de teste"));

        assertThatThrownBy(() -> tentarOperacaoNovamente.marcarNovaTentativa(ID))
                .isInstanceOf(OperacaoFinalizadaException.class);
        verify(transacoes, times(1)).marcarNovaTentativa(ID);
    }

    private static OptimisticLockingFailureException conflito() {
        return new OptimisticLockingFailureException("conflito de teste");
    }
}
