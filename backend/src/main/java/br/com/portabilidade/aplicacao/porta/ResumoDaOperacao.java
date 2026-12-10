package br.com.portabilidade.aplicacao.porta;

import br.com.portabilidade.dominio.operacao.SituacaoAcompanhamento;
import br.com.portabilidade.dominio.operacao.StatusOperacao;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** O que o painel mostra de cada operação. */
public record ResumoDaOperacao(UUID id, String beneficiarioId, long quantidadeParcelas, BigDecimal valorTotal,
        StatusOperacao status, SituacaoAcompanhamento situacaoAcompanhamento, Instant criadaEm) {
}
