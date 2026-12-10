package br.com.portabilidade.dominio.agenda;

/** A parcela foi dada como inelegível sem o motivo. */
public class ElegibilidadeInvalidaException extends RuntimeException {

    public ElegibilidadeInvalidaException(String mensagem) {
        super(mensagem);
    }
}
