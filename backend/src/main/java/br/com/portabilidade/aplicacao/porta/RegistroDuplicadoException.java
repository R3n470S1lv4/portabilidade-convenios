package br.com.portabilidade.aplicacao.porta;

/** A gravação repetiria algo que deve ser único. Nada foi gravado. */
public class RegistroDuplicadoException extends RuntimeException {

    public RegistroDuplicadoException(Throwable causa) {
        super("registro duplicado", causa);
    }
}
