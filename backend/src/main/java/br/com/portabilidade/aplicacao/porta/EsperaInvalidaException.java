package br.com.portabilidade.aplicacao.porta;

/** A espera até a próxima consulta é ausente ou negativa. */
public class EsperaInvalidaException extends RuntimeException {

    public EsperaInvalidaException(String mensagem) {
        super(mensagem);
    }
}
