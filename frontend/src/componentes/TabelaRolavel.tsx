import type { ReactNode } from 'react';

type Props = { readonly rotulo: string; readonly children: ReactNode };

/** Recebe o foco para rolar pelo teclado em telas estreitas. */
export function TabelaRolavel({ rotulo, children }: Props) {
  return (
    <div className="tabela-rolavel" role="region" aria-label={rotulo} tabIndex={0}>
      <table>{children}</table>
    </div>
  );
}
