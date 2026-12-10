package br.com.portabilidade.dominio.autorizacao;

/** A autorização está incompleta. */
public class AutorizacaoInvalidaException extends RuntimeException {

    public AutorizacaoInvalidaException(String mensagem) {
        super(mensagem);
    }
}
