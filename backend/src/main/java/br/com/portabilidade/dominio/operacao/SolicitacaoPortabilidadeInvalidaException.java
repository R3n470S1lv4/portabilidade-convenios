package br.com.portabilidade.dominio.operacao;

/** A solicitação está incompleta ou repete parcelas. */
public class SolicitacaoPortabilidadeInvalidaException extends RuntimeException {

    public SolicitacaoPortabilidadeInvalidaException(String mensagem) {
        super(mensagem);
    }
}
