package br.com.portabilidade.infra.web;

record AutorizacaoRequest(@Identificador String beneficiarioId, @Identificador String convenioId) {

    AutorizacaoRequest {
        beneficiarioId = EspacosDasPontas.remover(beneficiarioId);
        convenioId = EspacosDasPontas.remover(convenioId);
    }
}
