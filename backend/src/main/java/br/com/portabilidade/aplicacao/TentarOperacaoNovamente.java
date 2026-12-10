package br.com.portabilidade.aplicacao;

import br.com.portabilidade.aplicacao.porta.OperacaoComEventos;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;

/**
 * Pedido do operador. Só marca a operação: quem chama a Central é o processador. Sem @Transactional: cada reaplicação,
 * depois de um conflito, precisa de uma transação nova.
 */
@Service
public class TentarOperacaoNovamente {

    private static final Logger LOG = LoggerFactory.getLogger(TentarOperacaoNovamente.class);
    private static final int MAXIMO_DE_REAPLICACOES = 3;

    private final TransacoesDaNovaTentativa transacoes;

    TentarOperacaoNovamente(TransacoesDaNovaTentativa transacoes) {
        this.transacoes = transacoes;
    }

    /**
     * Devolve a operação como ficou. Não tem efeito se o acompanhamento dela já está em andamento.
     *
     * @throws OperacaoNaoEncontradaException se ela não existir
     * @throws br.com.portabilidade.dominio.operacao.OperacaoFinalizadaException se a Central já a decidiu
     * @throws OptimisticLockingFailureException se o conflito com outras gravações persistir
     */
    public OperacaoComEventos marcarNovaTentativa(UUID id) {
        for (int conflitos = 0; conflitos < MAXIMO_DE_REAPLICACOES; conflitos++) {
            try {
                return transacoes.marcarNovaTentativa(id);
            } catch (OptimisticLockingFailureException e) {
                LOG.info("A operação {} mudou durante o pedido de nova tentativa, que será reaplicado", id);
            }
        }
        return transacoes.marcarNovaTentativa(id);
    }
}
