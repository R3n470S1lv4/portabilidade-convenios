package br.com.portabilidade.aplicacao;

/** A chave de idempotência já foi usada em um pedido com outro conteúdo. */
public class ChaveIdempotenciaConflitoException extends RuntimeException {

    public ChaveIdempotenciaConflitoException() {
        super("chave de idempotência já usada com outro conteúdo");
    }
}
