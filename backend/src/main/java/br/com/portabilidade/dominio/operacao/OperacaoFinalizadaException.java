package br.com.portabilidade.dominio.operacao;

/** A Central já decidiu a operação: não há o que tentar de novo. */
public class OperacaoFinalizadaException extends RuntimeException {

    public OperacaoFinalizadaException(String mensagem) {
        super(mensagem);
    }
}
