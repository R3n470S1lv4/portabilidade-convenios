package br.com.portabilidade.aplicacao.porta;

/** O pedido a enviar à Central está incompleto. */
public class PedidoPortabilidadeInvalidoException extends RuntimeException {

    public PedidoPortabilidadeInvalidoException(String mensagem) {
        super(mensagem);
    }
}
