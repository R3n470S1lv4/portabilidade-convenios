package br.com.portabilidade.dominio.operacao;

/** O status é ausente ou não combina com os demais dados da situação. */
public class SituacaoOperacaoInvalidaException extends RuntimeException {

    public SituacaoOperacaoInvalidaException(String mensagem) {
        super(mensagem);
    }
}
