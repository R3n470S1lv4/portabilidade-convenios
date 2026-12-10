package br.com.portabilidade.dominio.operacao;

/** O acompanhamento gravado está incompleto. */
public class AcompanhamentoInvalidoException extends RuntimeException {

    public AcompanhamentoInvalidoException(String mensagem) {
        super(mensagem);
    }
}
