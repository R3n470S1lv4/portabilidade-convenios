package br.com.portabilidade.dominio.operacao;

/** Algum limite ou espera do acompanhamento não faz sentido. */
public class PoliticaAcompanhamentoInvalidaException extends RuntimeException {

    public PoliticaAcompanhamentoInvalidaException(String mensagem) {
        super(mensagem);
    }
}
