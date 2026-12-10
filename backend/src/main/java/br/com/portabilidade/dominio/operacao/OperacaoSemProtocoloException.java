package br.com.portabilidade.dominio.operacao;

/** A operação foi confirmada sem que a Central a tivesse registrado. */
public class OperacaoSemProtocoloException extends RuntimeException {

    public OperacaoSemProtocoloException(String mensagem) {
        super(mensagem);
    }
}
