package br.com.portabilidade.infra.web;

import br.com.portabilidade.aplicacao.ParcelaAvaliada;
import br.com.portabilidade.dominio.agenda.MotivoInelegibilidade;
import br.com.portabilidade.dominio.agenda.Parcela;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

record AgendaResponse(String beneficiarioId, List<ParcelaResponse> parcelas) {

    static AgendaResponse de(String beneficiarioId, List<ParcelaAvaliada> avaliadas) {
        List<ParcelaResponse> parcelas = avaliadas.stream().map(ParcelaResponse::de).toList();
        return new AgendaResponse(beneficiarioId, parcelas);
    }

    /** O motivo é nulo quando a parcela é elegível, como pede o contrato. */
    record ParcelaResponse(String parcelaId, String convenioId, BigDecimal valor, LocalDate dataDesconto,
            String status, boolean elegivel, MotivoInelegibilidade motivoInelegibilidade) {

        static ParcelaResponse de(ParcelaAvaliada avaliada) {
            Parcela parcela = avaliada.parcela();
            Optional<MotivoInelegibilidade> motivo = avaliada.elegibilidade().motivoInelegibilidade();
            boolean elegivel = motivo.isEmpty();
            return new ParcelaResponse(parcela.parcelaId(), parcela.convenioId(), parcela.valor(),
                    parcela.dataDesconto(), parcela.status(), elegivel, motivo.orElse(null));
        }
    }
}
