package br.com.portabilidade.aplicacao;

/** O beneficiário ainda não autorizou nenhum convênio. */
public class SemAutorizacaoException extends RuntimeException {

    public SemAutorizacaoException() {
        super("beneficiário sem nenhuma autorização registrada");
    }
}
