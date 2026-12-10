import { enviar } from './cliente';

export type PedidoDeAutorizacao = {
  readonly beneficiarioId: string;
  readonly convenioId: string;
};

export type Autorizacao = PedidoDeAutorizacao & {
  readonly autorizacaoId: string;
  readonly registradaEm: string;
};

export type RegistroDeAutorizacao = {
  readonly autorizacao: Autorizacao;
  readonly jaExistia: boolean;
};

export async function registrarAutorizacao(pedido: PedidoDeAutorizacao): Promise<RegistroDeAutorizacao> {
  const { status, corpo } = await enviar<Autorizacao>('/autorizacoes', pedido);
  return { autorizacao: corpo, jaExistia: status === 200 };
}
