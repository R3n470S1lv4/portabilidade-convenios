package br.com.centralsimulada.operacao;

public class OperacaoRecusadaException extends RuntimeException {

    private final String motivo;

    OperacaoRecusadaException(String motivo) {
        super("operação recusada no registro: " + motivo);
        this.motivo = motivo;
    }

    String motivo() {
        return motivo;
    }
}
