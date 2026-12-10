import type { Status } from '../../api/operacoes';
import { STATUS } from './textos';

type Props = { readonly status: Status };

/** O texto diz o status; a cor só reforça. */
export function EtiquetaDeStatus({ status }: Props) {
  return <span className={`etiqueta etiqueta-${status.toLowerCase()}`}>{STATUS[status]}</span>;
}
