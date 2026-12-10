package br.com.portabilidade.aplicacao;

import br.com.portabilidade.dominio.operacao.ContaRecebimento;
import java.util.List;
import java.util.UUID;

/** O que a tela pede. Valores, convênios e datas não vêm dela, e sim da agenda. */
public record PedidoDeOperacao(UUID chaveIdempotencia, String beneficiarioId, List<String> parcelaIds,
        ContaRecebimento contaRecebimento) {

    public PedidoDeOperacao {
        parcelaIds = List.copyOf(parcelaIds);
    }

    /** Protegido: o gerado pelo record exibiria a chave em logs e exceções. */
    @Override
    public String toString() {
        return "PedidoDeOperacao[beneficiarioId=" + beneficiarioId + ", parcelaIds=" + parcelaIds + "]";
    }
}
