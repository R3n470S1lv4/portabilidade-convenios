package br.com.portabilidade.aplicacao;

import br.com.portabilidade.aplicacao.porta.FilaDeOperacoes;
import br.com.portabilidade.aplicacao.porta.OperacaoComEventos;
import br.com.portabilidade.aplicacao.porta.OperacaoLida;
import br.com.portabilidade.aplicacao.porta.Operacoes;
import br.com.portabilidade.dominio.operacao.OperacaoPortabilidade;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** A transação da nova tentativa. É um bean à parte porque a transação só abre em chamadas entre beans. */
@Component
class TransacoesDaNovaTentativa {

    private final FilaDeOperacoes fila;
    private final Operacoes operacoes;
    private final Clock relogio;

    TransacoesDaNovaTentativa(FilaDeOperacoes fila, Operacoes operacoes, Clock relogio) {
        this.fila = fila;
        this.operacoes = operacoes;
        this.relogio = relogio;
    }

    /**
     * Devolve a operação como ficou.
     *
     * @throws OperacaoNaoEncontradaException se ela não existir
     * @throws br.com.portabilidade.dominio.operacao.OperacaoFinalizadaException se a Central já a decidiu
     * @throws org.springframework.dao.OptimisticLockingFailureException se outro a alterou depois da leitura
     */
    @Transactional
    OperacaoComEventos marcarNovaTentativa(UUID id) {
        OperacaoLida lida = fila.buscar(id).orElseThrow(OperacaoNaoEncontradaException::new);
        OperacaoPortabilidade operacao = lida.operacao();
        operacao.tentarNovamente(relogio.instant());
        // Sem mudança, o Hibernate não grava nada, e a versão continua a mesma.
        fila.atualizar(operacao, lida.versao());
        return operacoes.buscarPeloId(id).orElseThrow(OperacaoNaoEncontradaException::new);
    }
}
