package br.com.centralsimulada.operacao;

/** Define como a Central decide cada pedido. */
public interface EstrategiaDecisao {

    SituacaoOperacao decidir(PedidoPortabilidade pedido);
}
