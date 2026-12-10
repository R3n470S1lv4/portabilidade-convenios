package br.com.portabilidade.infra.web;

import br.com.portabilidade.dominio.autorizacao.Autorizacao;
import java.time.Instant;

record AutorizacaoResponse(String autorizacaoId, String beneficiarioId, String convenioId, Instant registradaEm) {

    static AutorizacaoResponse de(Autorizacao autorizacao) {
        return new AutorizacaoResponse(autorizacao.autorizacaoId(), autorizacao.beneficiarioId(),
                autorizacao.convenioId(), autorizacao.registradaEm());
    }
}
