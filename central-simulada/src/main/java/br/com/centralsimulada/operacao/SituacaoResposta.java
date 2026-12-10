package br.com.centralsimulada.operacao;

/** Formato JSON do contrato, em que o motivo é nulo quando não há rejeição. */
record SituacaoResposta(StatusOperacao status, String motivoRejeicao) {

    static SituacaoResposta de(SituacaoOperacao situacao) {
        return new SituacaoResposta(situacao.status(), situacao.motivoRejeicao().orElse(null));
    }
}
