import { useMutation } from '@tanstack/react-query';
import { useState } from 'react';
import { registrarAutorizacao } from '../../api/autorizacoes';
import { useErrosDosCampos } from '../../componentes/useErrosDosCampos';
import { temErros } from '../../errosDosCampos';
import { type Campo, CAMPOS, normalizarPedido, obterErrosDosCampos, validarPedido } from './pedido';

/** Estado do formulário, que deve receber a referência `formulario`. */
export function useRegistroDeAutorizacao() {
  const [valores, setValores] = useState({ beneficiarioId: '', convenioId: '' });
  const { formulario, erros, mostrarErros, limparErro } = useErrosDosCampos(CAMPOS);
  const { mutate, reset, data, error, isPending } = useMutation({ mutationFn: registrarAutorizacao });

  function mudar(campo: Campo, valor: string) {
    setValores((atuais) => ({ ...atuais, [campo]: valor }));
    limparErro(campo);
  }

  function enviar() {
    const pedido = normalizarPedido(valores);
    const errosDoPedido = validarPedido(pedido);
    mostrarErros(errosDoPedido);
    if (temErros(errosDoPedido)) {
      reset();
      return;
    }
    mutate(pedido, { onError: (falha) => mostrarErros(obterErrosDosCampos(falha)) });
  }

  // O erro que aponta campos já aparece neles.
  const erroEhDosCampos = error !== null && temErros(obterErrosDosCampos(error));

  return {
    formulario,
    valores,
    erros,
    registro: data,
    erroGeral: erroEhDosCampos ? null : error,
    enviando: isPending,
    mudar,
    enviar,
  };
}
