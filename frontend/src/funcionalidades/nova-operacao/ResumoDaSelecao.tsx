import type { Parcela } from '../../api/agenda';
import { formatarMoeda } from '../../formatacao';
import { somarValores } from './parcelas';

type Props = { readonly selecionadas: readonly Parcela[] };

export function ResumoDaSelecao({ selecionadas }: Props) {
  const total = somarValores(selecionadas.map(({ valor }) => valor));
  return (
    <p className="total" aria-live="polite">
      {`${descreverQuantidade(selecionadas.length)}. Total: ${formatarMoeda(total)}`}
    </p>
  );
}

function descreverQuantidade(quantidade: number): string {
  if (quantidade === 0) {
    return 'Nenhuma parcela selecionada';
  }
  return quantidade === 1 ? '1 parcela selecionada' : `${quantidade} parcelas selecionadas`;
}
