package br.com.portabilidade.infra.web;

import br.com.portabilidade.aplicacao.porta.OperacaoComEventos;
import br.com.portabilidade.dominio.operacao.Acompanhamento;
import br.com.portabilidade.dominio.operacao.ContaRecebimento;
import br.com.portabilidade.dominio.operacao.EventoOperacao;
import br.com.portabilidade.dominio.operacao.OperacaoPortabilidade;
import br.com.portabilidade.dominio.operacao.ParcelaDaOperacao;
import br.com.portabilidade.dominio.operacao.SituacaoAcompanhamento;
import br.com.portabilidade.dominio.operacao.SolicitacaoPortabilidade;
import br.com.portabilidade.dominio.operacao.StatusOperacao;
import br.com.portabilidade.dominio.operacao.TipoEvento;
import br.com.portabilidade.dominio.operacao.TipoFalha;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** O que ainda não existe vai nulo, como pede o contrato. */
record OperacaoResponse(UUID id, String beneficiarioId, StatusOperacao status, String protocolo,
        String motivoRejeicao, Instant criadaEm, BigDecimal valorTotal, List<ParcelaResponse> parcelas,
        ContaResponse contaRecebimento, AcompanhamentoResponse acompanhamento, List<EventoResponse> eventos) {

    static OperacaoResponse de(OperacaoComEventos operacaoComEventos) {
        OperacaoPortabilidade operacao = operacaoComEventos.operacao();
        SolicitacaoPortabilidade solicitacao = operacao.solicitacao();
        StatusOperacao status = operacao.situacao().status();
        return new OperacaoResponse(
                operacao.id(),
                solicitacao.beneficiarioId(),
                status,
                operacao.situacao().protocolo().orElse(null),
                operacao.situacao().motivoRejeicao().orElse(null),
                operacao.criadaEm(),
                operacao.valorTotal(),
                solicitacao.parcelas().stream().map(ParcelaResponse::de).toList(),
                ContaResponse.de(solicitacao.contaRecebimento(), status),
                AcompanhamentoResponse.de(operacao.acompanhamento()),
                operacaoComEventos.eventos().stream().map(EventoResponse::de).toList());
    }

    record ParcelaResponse(String parcelaId, String convenioId, BigDecimal valor, LocalDate dataDesconto) {

        static ParcelaResponse de(ParcelaDaOperacao parcela) {
            return new ParcelaResponse(parcela.parcelaId(), parcela.convenioId(), parcela.valor(),
                    parcela.dataDesconto());
        }
    }

    /** A conta só sai mascarada. */
    record ContaResponse(String banco, String agencia, String contaMascarada, SituacaoDaConta situacao) {

        static ContaResponse de(ContaRecebimento conta, StatusOperacao status) {
            return new ContaResponse(conta.banco(), conta.agencia(), conta.contaMascarada(),
                    SituacaoDaConta.de(status));
        }
    }

    enum SituacaoDaConta {
        SOLICITADA,
        VIGENTE,
        NAO_APLICADA;

        static SituacaoDaConta de(StatusOperacao status) {
            return switch (status) {
                case PENDENTE -> SOLICITADA;
                case CONFIRMADA -> VIGENTE;
                case REJEITADA -> NAO_APLICADA;
            };
        }
    }

    record AcompanhamentoResponse(SituacaoAcompanhamento situacao, Instant ultimaTentativaEm) {

        static AcompanhamentoResponse de(Acompanhamento acompanhamento) {
            return new AcompanhamentoResponse(acompanhamento.situacao(),
                    acompanhamento.ultimaTentativaEm().orElse(null));
        }
    }

    record EventoResponse(Instant ocorridoEm, TipoEvento tipo, TipoFalha tipoFalha, StatusOperacao statusAnterior,
            StatusOperacao statusNovo, String detalhe) {

        static EventoResponse de(EventoOperacao evento) {
            return new EventoResponse(evento.ocorridoEm(), evento.tipo(), evento.tipoFalha().orElse(null),
                    evento.statusAnterior().orElse(null), evento.statusNovo().orElse(null),
                    evento.detalhe().orElse(null));
        }
    }
}
