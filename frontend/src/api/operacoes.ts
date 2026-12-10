import { enviar } from './cliente';

export type ContaRecebimento = {
  readonly banco: string;
  readonly agencia: string;
  readonly conta: string;
};

export type PedidoDeOperacao = {
  readonly beneficiarioId: string;
  readonly parcelaIds: readonly string[];
  readonly contaRecebimento: ContaRecebimento;
};

export type OperacaoCriada = { readonly id: string };

/** Repetir o pedido com a mesma chave devolve a operação já criada. */
export async function criarOperacao(pedido: PedidoDeOperacao, chaveIdempotencia: string): Promise<OperacaoCriada> {
  const { corpo } = await enviar<OperacaoCriada>('/operacoes', pedido, { 'Idempotency-Key': chaveIdempotencia });
  return corpo;
}
