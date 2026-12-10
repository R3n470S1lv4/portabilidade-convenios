package br.com.portabilidade.aplicacao;

/** Alguma quantidade ou duração do processamento não faz sentido. */
public class ParametrosDoProcessamentoInvalidosException extends RuntimeException {

    public ParametrosDoProcessamentoInvalidosException(String mensagem) {
        super(mensagem);
    }
}
