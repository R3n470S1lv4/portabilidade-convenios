package br.com.portabilidade.aplicacao.porta;

import br.com.portabilidade.dominio.operacao.ContaRecebimento;
import java.util.List;
import java.util.UUID;

public record PedidoPortabilidade(UUID chaveIdempotencia, String beneficiarioId, List<String> parcelas,
        String credorCessionario, ContaRecebimento contaRecebimento) {

    public PedidoPortabilidade {
        parcelas = List.copyOf(parcelas);
    }

    /** Protegido: o gerado pelo record exibiria a chave e a conta em logs e exceções. */
    @Override
    public String toString() {
        return "PedidoPortabilidade[beneficiarioId=" + beneficiarioId + ", parcelas=" + parcelas + "]";
    }
}
