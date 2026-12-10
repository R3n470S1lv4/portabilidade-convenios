import type { PedidoDeAutorizacao } from '../../api/autorizacoes';
import { ErroDaApi } from '../../api/erros';
import { type ErrosDosCampos, reunirErros } from '../../errosDosCampos';
import { normalizarIdentificador, validarIdentificador } from '../../identificador';

export const CAMPOS = ['beneficiarioId', 'convenioId'] as const;

export type Campo = (typeof CAMPOS)[number];

export function normalizarPedido(digitado: PedidoDeAutorizacao): PedidoDeAutorizacao {
  return {
    beneficiarioId: normalizarIdentificador(digitado.beneficiarioId),
    convenioId: normalizarIdentificador(digitado.convenioId),
  };
}

export function validarPedido(pedido: PedidoDeAutorizacao): ErrosDosCampos<Campo> {
  return reunirErros(CAMPOS, (campo) => validarIdentificador(pedido[campo]));
}

export function obterErrosDosCampos(erro: Error): ErrosDosCampos<Campo> {
  if (!(erro instanceof ErroDaApi)) {
    return {};
  }
  return reunirErros(CAMPOS, (campo) => erro.campos.find((invalido) => invalido.campo === campo)?.mensagem);
}
