import type { ReactNode } from 'react';

type Props = { readonly titulo: string; readonly children: ReactNode };

export function Pagina({ titulo, children }: Props) {
  return (
    <main className="pagina">
      <title>{`${titulo} | Portabilidade de Convênios`}</title>
      <h1>{titulo}</h1>
      {children}
    </main>
  );
}
