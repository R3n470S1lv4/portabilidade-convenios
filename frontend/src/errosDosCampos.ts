export type ErrosDosCampos<Campo extends string> = { readonly [campo in Campo]?: string | undefined };

/** Guarda só os campos que têm erro. */
export function reunirErros<Campo extends string>(
  campos: readonly Campo[],
  obterErro: (campo: Campo) => string | null | undefined,
): ErrosDosCampos<Campo> {
  const erros: Partial<Record<Campo, string>> = {};
  for (const campo of campos) {
    const mensagem = obterErro(campo);
    if (mensagem) {
      erros[campo] = mensagem;
    }
  }
  return erros;
}

export function temErros(erros: ErrosDosCampos<string>): boolean {
  return Object.values(erros).some((mensagem) => mensagem !== undefined);
}
