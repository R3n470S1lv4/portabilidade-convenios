import { buscar, enviar } from './cliente';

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

export type Status = 'PENDENTE' | 'CONFIRMADA' | 'REJEITADA';

export type SituacaoAcompanhamento =
  | 'AUTOMATICO'
  | 'NOVA_TENTATIVA'
  | 'FALHA_INTEGRACAO'
  | 'EM_ANALISE_PROLONGADA'
  | 'ENCERRADO';

export type SituacaoDaConta = 'SOLICITADA' | 'VIGENTE' | 'NAO_APLICADA';

export type TipoDeFalha = 'INDISPONIBILIDADE' | 'TIMEOUT' | 'RESPOSTA_INESPERADA' | 'RECUSA_TECNICA';

export type TipoDeEvento =
  | 'OPERACAO_SOLICITADA'
  | 'PROTOCOLO_RECEBIDO'
  | 'FALHA_INTEGRACAO'
  | 'TENTATIVAS_ESGOTADAS'
  | 'ACOMPANHAMENTO_PAUSADO'
  | 'NOVA_TENTATIVA'
  | 'CONFIRMADA'
  | 'REJEITADA'
  | 'CONTA_ATUALIZADA';

export type Evento = {
  readonly ocorridoEm: string;
  readonly tipo: TipoDeEvento;
  readonly tipoFalha: TipoDeFalha | null;
  /** Os status só vêm preenchidos quando o evento muda o status. */
  readonly statusAnterior: Status | null;
  readonly statusNovo: Status | null;
  readonly detalhe: string | null;
};

export type ParcelaDaOperacao = {
  readonly parcelaId: string;
  readonly convenioId: string;
  readonly valor: number;
  readonly dataDesconto: string;
};

export type ContaDaOperacao = {
  readonly banco: string;
  readonly agencia: string;
  readonly contaMascarada: string;
  readonly situacao: SituacaoDaConta;
};

export type Operacao = {
  readonly id: string;
  readonly beneficiarioId: string;
  readonly status: Status;
  readonly protocolo: string | null;
  readonly motivoRejeicao: string | null;
  readonly criadaEm: string;
  readonly valorTotal: number;
  readonly parcelas: readonly ParcelaDaOperacao[];
  readonly contaRecebimento: ContaDaOperacao;
  readonly acompanhamento: {
    readonly situacao: SituacaoAcompanhamento;
    readonly ultimaTentativaEm: string | null;
  };
  /** Em ordem cronológica. */
  readonly eventos: readonly Evento[];
};

export type OperacaoDoPainel = {
  readonly id: string;
  readonly beneficiarioId: string;
  readonly quantidadeParcelas: number;
  readonly valorTotal: number;
  readonly status: Status;
  readonly situacaoAcompanhamento: SituacaoAcompanhamento;
  readonly criadaEm: string;
};

/** Da mais recente para a mais antiga. */
export async function buscarOperacoes(): Promise<readonly OperacaoDoPainel[]> {
  const { operacoes } = await buscar<{ readonly operacoes: readonly OperacaoDoPainel[] }>('/operacoes');
  return operacoes;
}

export function buscarOperacao(id: string): Promise<Operacao> {
  return buscar<Operacao>(`/operacoes/${encodeURIComponent(id)}`);
}

/** Só aceita o pedido: a resposta da Central chega pelas consultas seguintes. */
export async function tentarNovamente(id: string): Promise<Operacao> {
  const { corpo } = await enviar<Operacao>(`/operacoes/${encodeURIComponent(id)}/tentativas`, {});
  return corpo;
}
