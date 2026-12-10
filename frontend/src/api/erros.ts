export const MENSAGEM_SERVIDOR_INACESSIVEL = 'Não foi possível acessar o servidor. Tente novamente.';

const CODIGOS = [
  'VALIDACAO',
  'REQUISICAO_INVALIDA',
  'SEM_AUTORIZACAO',
  'OPERACAO_NAO_ENCONTRADA',
  'CHAVE_IDEMPOTENCIA_CONFLITO',
  'OPERACAO_FINALIZADA',
  'PARCELA_INELEGIVEL',
  'CENTRAL_RESPOSTA_INESPERADA',
  'CENTRAL_INDISPONIVEL',
  'CENTRAL_TIMEOUT',
  'ERRO_INTERNO',
] as const;

export type CodigoErro = (typeof CODIGOS)[number] | 'DESCONHECIDO';

export type CampoInvalido = { readonly campo: string; readonly mensagem: string };
export type ParcelaRecusada = { readonly parcelaId: string; readonly motivo: string };

type Problema = {
  readonly codigo: string;
  readonly detail: string;
  readonly campos?: readonly CampoInvalido[];
  readonly parcelas?: readonly ParcelaRecusada[];
};

/** Erro explicado pelo backend. A mensagem está em português e pode ser exibida. */
export class ErroDaApi extends Error {
  readonly status: number;
  readonly codigo: CodigoErro;
  readonly campos: readonly CampoInvalido[];
  readonly parcelas: readonly ParcelaRecusada[];

  constructor(status: number, problema: Problema) {
    super(problema.detail);
    this.name = 'ErroDaApi';
    this.status = status;
    this.codigo = CODIGOS.find((codigo) => codigo === problema.codigo) ?? 'DESCONHECIDO';
    this.campos = problema.campos ?? [];
    this.parcelas = problema.parcelas ?? [];
  }
}

/** Sem resposta, ou resposta que não veio da nossa API (ex.: backend desligado). */
export class ServidorInacessivel extends Error {
  /** A causa serve só para diagnóstico; a tela mostra a mensagem. */
  constructor(causa?: unknown) {
    super(MENSAGEM_SERVIDOR_INACESSIVEL, { cause: causa });
    this.name = 'ServidorInacessivel';
  }
}

export function ehProblema(corpo: unknown): corpo is Problema {
  return typeof corpo === 'object' && corpo !== null
    && 'codigo' in corpo && typeof corpo.codigo === 'string'
    && 'detail' in corpo && typeof corpo.detail === 'string';
}

/** Os demais erros (4xx) se repetiriam com os mesmos dados. */
export function valeTentarDeNovo(erro: Error): boolean {
  return !(erro instanceof ErroDaApi) || erro.status >= 500;
}
