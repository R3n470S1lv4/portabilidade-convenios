import { useRef, useState } from 'react';
import { flushSync } from 'react-dom';
import type { ErrosDosCampos } from '../errosDosCampos';

/** Erros de um formulário, que deve receber a referência `formulario`. `campos` segue a ordem da tela. */
export function useErrosDosCampos<Campo extends string>(
  campos: readonly Campo[],
  iniciais: ErrosDosCampos<Campo> = {},
) {
  const formulario = useRef<HTMLFormElement>(null);
  const [erros, definirErros] = useState(iniciais);

  /** Mostra e anuncia os erros e leva o foco ao primeiro campo com erro. */
  function mostrarErros(novosErros: ErrosDosCampos<Campo>) {
    // Aplicados já, para o campo receber o foco com o erro associado. A limpeza antes recria os alertas:
    // sem ela, uma mensagem igual à anterior não seria anunciada.
    flushSync(() => definirErros({}));
    flushSync(() => definirErros(novosErros));
    const primeiro = campos.find((campo) => novosErros[campo] !== undefined);
    if (primeiro !== undefined) {
      formulario.current?.querySelector<HTMLInputElement>(`[name="${primeiro}"]:enabled`)?.focus();
    }
  }

  function limparErro(campo: Campo) {
    definirErros((atuais) => ({ ...atuais, [campo]: undefined }));
  }

  return { formulario, erros, definirErros, mostrarErros, limparErro };
}
