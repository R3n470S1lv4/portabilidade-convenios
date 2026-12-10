package br.com.centralsimulada.operacao;

import org.springframework.stereotype.Component;

@Component
class SempreConfirma implements EstrategiaDecisao {

    @Override
    public SituacaoOperacao decidir(PedidoPortabilidade pedido) {
        return SituacaoOperacao.confirmada();
    }
}
