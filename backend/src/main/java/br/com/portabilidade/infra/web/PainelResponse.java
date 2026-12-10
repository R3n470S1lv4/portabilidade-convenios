package br.com.portabilidade.infra.web;

import br.com.portabilidade.aplicacao.porta.ResumoDaOperacao;
import br.com.portabilidade.dominio.operacao.SituacaoAcompanhamento;
import br.com.portabilidade.dominio.operacao.StatusOperacao;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

record PainelResponse(List<ResumoResponse> operacoes) {

    static PainelResponse de(List<ResumoDaOperacao> resumos) {
        return new PainelResponse(resumos.stream().map(ResumoResponse::de).toList());
    }

    record ResumoResponse(UUID id, String beneficiarioId, long quantidadeParcelas, BigDecimal valorTotal,
            StatusOperacao status, SituacaoAcompanhamento situacaoAcompanhamento, Instant criadaEm) {

        static ResumoResponse de(ResumoDaOperacao resumo) {
            return new ResumoResponse(resumo.id(), resumo.beneficiarioId(), resumo.quantidadeParcelas(),
                    resumo.valorTotal(), resumo.status(), resumo.situacaoAcompanhamento(), resumo.criadaEm());
        }
    }
}
