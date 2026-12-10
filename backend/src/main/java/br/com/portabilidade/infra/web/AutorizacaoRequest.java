package br.com.portabilidade.infra.web;

record AutorizacaoRequest(@Identificador String beneficiarioId, @Identificador String convenioId) {

    AutorizacaoRequest {
        beneficiarioId = removerEspacosDasPontas(beneficiarioId);
        convenioId = removerEspacosDasPontas(convenioId);
    }

    private static String removerEspacosDasPontas(String valor) {
        // Campo ausente continua nulo, e a validação o recusa.
        return valor == null ? null : valor.trim();
    }
}
