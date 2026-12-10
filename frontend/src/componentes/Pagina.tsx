import type { ReactNode } from 'react';

type Props = { readonly titulo: string; readonly children: ReactNode };

export function Pagina({ titulo, children }: Props) {
  return (
    <main className="pagina">
      <title>{`${titulo} | Portabilidade de Convênios`}</title>
      {/* Recebe o foco ao navegar (useFocoNoTitulo). */}
      <h1 tabIndex={-1}>{titulo}</h1>
      {children}
    </main>
  );
}
