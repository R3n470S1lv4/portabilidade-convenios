import { useId } from 'react';
import type { Evento } from '../../api/operacoes';
import { formatarDataHoraComSegundos } from '../../formatacao';
import { descreverMudancaDeStatus, EVENTO, TIPO_DA_FALHA } from './textos';

type Props = { readonly eventos: readonly Evento[] };

export function Trilha({ eventos }: Props) {
  const idDoTitulo = useId();
  return (
    <section>
      <h2 id={idDoTitulo}>Trilha</h2>
      <ol className="trilha" aria-labelledby={idDoTitulo}>
        {/* A trilha só cresce no fim, então a posição identifica o evento. */}
        {eventos.map((evento, posicao) => <EventoDaTrilha key={posicao} evento={evento} />)}
      </ol>
    </section>
  );
}

function EventoDaTrilha({ evento }: { readonly evento: Evento }) {
  const { ocorridoEm, tipo, tipoFalha, statusAnterior, statusNovo, detalhe } = evento;
  return (
    <li>
      <p>
        <time dateTime={ocorridoEm}>{formatarDataHoraComSegundos(ocorridoEm)}</time> <strong>{EVENTO[tipo]}</strong>
      </p>
      {tipoFalha !== null && <p>Tipo da falha: {TIPO_DA_FALHA[tipoFalha]}</p>}
      {statusNovo !== null && <p>Status: {descreverMudancaDeStatus(statusAnterior, statusNovo)}</p>}
      {detalhe !== null && <p>{detalhe}</p>}
    </li>
  );
}
