package br.com.portabilidade.aplicacao;

/** Não há operação com o identificador informado. */
public class OperacaoNaoEncontradaException extends RuntimeException {

    public OperacaoNaoEncontradaException() {
        super("operação não encontrada");
    }
}
