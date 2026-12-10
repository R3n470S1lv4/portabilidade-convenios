package br.com.portabilidade.dominio.operacao;

/** A parcela copiada para a operação está incompleta ou sem valor. */
public class ParcelaDaOperacaoInvalidaException extends RuntimeException {

    public ParcelaDaOperacaoInvalidaException(String mensagem) {
        super(mensagem);
    }
}
