package br.com.centralsimulada.operacao;

public class ChaveReutilizadaException extends RuntimeException {

    ChaveReutilizadaException() {
        super("chave de idempotência já usada com outro conteúdo");
    }
}
