import { ErroDaApi } from '../../api/erros';
import type { ContaRecebimento, PedidoDeOperacao } from '../../api/operacoes';
import { type ErrosDosCampos, reunirErros } from '../../errosDosCampos';

export const CAMPOS_DA_CONTA = ['banco', 'agencia', 'conta'] as const;
/** Na ordem da tela. */
export const CAMPOS = ['parcelaIds', ...CAMPOS_DA_CONTA] as const;

export type CampoDaConta = (typeof CAMPOS_DA_CONTA)[number];
export type Campo = (typeof CAMPOS)[number];

/** Um pedido que o operador quer fazer. Reenviá-lo usa a mesma chave, para não criar duas operações. */
export type Intencao = { readonly chave: string; readonly pedido: PedidoDeOperacao };

const FORMATO_BANCARIO = /^[0-9Xx.-]{1,20}$/;

export function montarPedido(
  beneficiarioId: string,
  parcelaIds: readonly string[],
  conta: ContaRecebimento,
): PedidoDeOperacao {
  return {
    beneficiarioId,
    // A agenda pode vir em outra ordem, e o pedido seria o mesmo.
    parcelaIds: [...parcelaIds].sort(),
    contaRecebimento: { banco: conta.banco.trim(), agencia: conta.agencia.trim(), conta: conta.conta.trim() },
  };
}

export function validarPedido({ parcelaIds, contaRecebimento }: PedidoDeOperacao): ErrosDosCampos<Campo> {
  return reunirErros(CAMPOS, (campo) => (campo === 'parcelaIds'
    ? validarSelecao(parcelaIds)
    : validarDadoBancario(contaRecebimento[campo])));
}

export function obterErrosDosCampos(erro: Error): ErrosDosCampos<Campo> {
  if (!(erro instanceof ErroDaApi)) {
    return {};
  }
  return reunirErros(CAMPOS, (campo) => {
    const nomeNaApi = campo === 'parcelaIds' ? campo : `contaRecebimento.${campo}`;
    return erro.campos.find((invalido) => invalido.campo === nomeNaApi)?.mensagem;
  });
}

export function ehConflitoDeChave(erro: Error): boolean {
  return erro instanceof ErroDaApi && erro.codigo === 'CHAVE_IDEMPOTENCIA_CONFLITO';
}

/** Mantém a intenção anterior se o conteúdo é o mesmo. */
export function obterIntencao(anterior: Intencao | null, pedido: PedidoDeOperacao): Intencao {
  return anterior !== null && temMesmoConteudo(anterior.pedido, pedido)
    ? anterior
    : { chave: crypto.randomUUID(), pedido };
}

// Os dois vêm de montarPedido, com os campos e as parcelas sempre na mesma ordem.
function temMesmoConteudo(um: PedidoDeOperacao, outro: PedidoDeOperacao): boolean {
  return JSON.stringify(um) === JSON.stringify(outro);
}

function validarSelecao(parcelaIds: readonly string[]): string | null {
  return parcelaIds.length === 0 ? 'Selecione ao menos uma parcela.' : null;
}

function validarDadoBancario(valor: string): string | null {
  if (valor === '') {
    return 'Preencha este campo.';
  }
  return FORMATO_BANCARIO.test(valor) ? null : 'Use até 20 caracteres: números, X, ponto ou hífen.';
}
