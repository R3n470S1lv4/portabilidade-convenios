import type { PedidoDeAutorizacao } from '../../api/autorizacoes';
import { ErroDaApi } from '../../api/erros';
import { normalizarIdentificador, validarIdentificador } from '../../identificador';

export const CAMPOS = ['beneficiarioId', 'convenioId'] as const;

export type Campo = (typeof CAMPOS)[number];
export type ErrosDosCampos = Readonly<Partial<Record<Campo, string>>>;

export function normalizarPedido(digitado: PedidoDeAutorizacao): PedidoDeAutorizacao {
  return {
    beneficiarioId: normalizarIdentificador(digitado.beneficiarioId),
    convenioId: normalizarIdentificador(digitado.convenioId),
  };
}

export function validarPedido(pedido: PedidoDeAutorizacao): ErrosDosCampos {
  return reunirErros((campo) => validarIdentificador(pedido[campo]));
}

export function obterErrosDosCampos(erro: Error): ErrosDosCampos {
  if (!(erro instanceof ErroDaApi)) {
    return {};
  }
  return reunirErros((campo) => erro.campos.find((invalido) => invalido.campo === campo)?.mensagem);
}

export function obterPrimeiroCampoComErro(erros: ErrosDosCampos): Campo | undefined {
  return CAMPOS.find((campo) => erros[campo] !== undefined);
}

function reunirErros(obterErro: (campo: Campo) => string | null | undefined): ErrosDosCampos {
  return Object.fromEntries(CAMPOS.flatMap((campo) => {
    const mensagem = obterErro(campo);
    return mensagem ? [[campo, mensagem]] : [];
  }));
}
