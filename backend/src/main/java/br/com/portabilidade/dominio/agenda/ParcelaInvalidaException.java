package br.com.portabilidade.dominio.agenda;

/** A parcela da agenda não respeita as regras do domínio. */
public class ParcelaInvalidaException extends RuntimeException {

    public ParcelaInvalidaException(String mensagem) {
        super(mensagem);
    }

    public ParcelaInvalidaException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
