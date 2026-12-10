package br.com.portabilidade.dominio.operacao;

/** A conta está incompleta. A mensagem cita só o nome do campo, nunca o valor. */
public class ContaRecebimentoInvalidaException extends RuntimeException {

    public ContaRecebimentoInvalidaException(String mensagem) {
        super(mensagem);
    }
}
