import { useMutation } from '@tanstack/react-query';
import { useState } from 'react';
import { flushSync } from 'react-dom';
import { registrarAutorizacao } from '../../api/autorizacoes';
import {
  type Campo,
  type ErrosDosCampos,
  normalizarPedido,
  obterErrosDosCampos,
  obterPrimeiroCampoComErro,
  validarPedido,
} from './pedido';

/** Estado do formulário. `aoInvalidar` recebe o primeiro campo com erro, da tela ou do backend. */
export function useRegistroDeAutorizacao(aoInvalidar: (campo: Campo) => void) {
  const [valores, setValores] = useState({ beneficiarioId: '', convenioId: '' });
  const [erros, setErros] = useState<ErrosDosCampos>({});
  const { mutate, reset, data, error, isPending } = useMutation({ mutationFn: registrarAutorizacao });

  function mostrarErros(novosErros: ErrosDosCampos): boolean {
    const campo = obterPrimeiroCampoComErro(novosErros);
    // Aplicados já, para o campo receber o foco com o erro associado. A limpeza antes recria os alertas:
    // sem ela, uma mensagem igual à anterior não seria anunciada.
    flushSync(() => setErros({}));
    flushSync(() => setErros(novosErros));
    if (campo === undefined) {
      return false;
    }
    aoInvalidar(campo);
    return true;
  }

  function mudar(campo: Campo, valor: string) {
    setValores((atuais) => ({ ...atuais, [campo]: valor }));
    setErros((atuais) => ({ ...atuais, [campo]: undefined }));
  }

  function enviar() {
    const pedido = normalizarPedido(valores);
    if (mostrarErros(validarPedido(pedido))) {
      reset();
      return;
    }
    mutate(pedido, { onError: (falha) => mostrarErros(obterErrosDosCampos(falha)) });
  }

  // O erro que aponta campos já aparece neles.
  const erroEhDosCampos = error !== null && obterPrimeiroCampoComErro(obterErrosDosCampos(error)) !== undefined;

  return {
    valores,
    erros,
    registro: data,
    erroGeral: erroEhDosCampos ? null : error,
    enviando: isPending,
    mudar,
    enviar,
  };
}
