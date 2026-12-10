package br.com.centralsimulada.operacao;

import java.time.Duration;
import java.util.Optional;

/** Como a Central trata um beneficiário. Sem redefinições, aceita o pedido, confirma e nunca falha. */
interface Cenario {

    /** @param numeroDaChamada quantas vezes a chave de idempotência já foi usada, contando esta */
    default CondicaoDaChamada aoRegistrar(int numeroDaChamada) {
        return CondicaoDaChamada.NORMAL;
    }

    default CondicaoDaChamada aoConsultar() {
        return CondicaoDaChamada.NORMAL;
    }

    /** Presente quando a Central recusa o pedido já no registro. */
    default Optional<String> motivoDaRecusa() {
        return Optional.empty();
    }

    /** Chamado uma única vez por operação, no registro. */
    default SituacaoOperacao decidir() {
        return SituacaoOperacao.confirmada();
    }

    default Duration atrasoDaDecisao(Duration atrasoPadrao) {
        return atrasoPadrao;
    }
}
