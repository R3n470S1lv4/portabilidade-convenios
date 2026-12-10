package br.com.centralsimulada.operacao;

public record SituacaoOperacao(StatusOperacao status, String motivoRejeicao) {

    public static SituacaoOperacao pendente() {
        return new SituacaoOperacao(StatusOperacao.PENDENTE, null);
    }

    public static SituacaoOperacao confirmada() {
        return new SituacaoOperacao(StatusOperacao.CONFIRMADA, null);
    }
}
