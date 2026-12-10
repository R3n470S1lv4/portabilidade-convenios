package br.com.centralsimulada.operacao;

/** A operação foi rejeitada sem um motivo. */
public class SituacaoOperacaoInvalidaException extends RuntimeException {

    SituacaoOperacaoInvalidaException(String mensagem) {
        super(mensagem);
    }
}
