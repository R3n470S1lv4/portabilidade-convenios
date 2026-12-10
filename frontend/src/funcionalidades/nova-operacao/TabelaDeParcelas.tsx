import { useId } from 'react';
import type { Parcela } from '../../api/agenda';
import { TabelaRolavel } from '../../componentes/TabelaRolavel';
import { formatarData, formatarMoeda } from '../../formatacao';
import { descreverMotivo, descreverStatus } from './parcelas';

type Props = {
  readonly parcelas: readonly Parcela[];
  readonly selecionadas: readonly Parcela[];
  readonly erro?: string | undefined;
  readonly bloqueada: boolean;
  readonly aoAlternar: (parcelaId: string) => void;
};

export function TabelaDeParcelas({ parcelas, selecionadas, erro, bloqueada, aoAlternar }: Props) {
  const idDoErro = useId();
  return (
    <fieldset className="parcelas" aria-describedby={erro === undefined ? undefined : idDoErro}>
      <legend>Parcelas</legend>
      <TabelaRolavel rotulo="Tabela de parcelas">
        <thead>
          <tr>
            <th scope="col">Selecionar</th>
            <th scope="col">Parcela</th>
            <th scope="col">Convênio</th>
            <th scope="col">Data do desconto</th>
            <th scope="col" className="numero">Valor</th>
            <th scope="col">Status</th>
            <th scope="col">Elegibilidade</th>
          </tr>
        </thead>
        <tbody>
          {parcelas.map((parcela) => (
            <LinhaDaParcela
              key={parcela.parcelaId}
              parcela={parcela}
              selecionada={selecionadas.includes(parcela)}
              bloqueada={bloqueada}
              aoAlternar={aoAlternar}
            />
          ))}
        </tbody>
      </TabelaRolavel>
      {erro !== undefined && <p id={idDoErro} role="alert" className="campo-erro">{erro}</p>}
    </fieldset>
  );
}

type PropsDaLinha = {
  readonly parcela: Parcela;
  readonly selecionada: boolean;
  readonly bloqueada: boolean;
  readonly aoAlternar: (parcelaId: string) => void;
};

function LinhaDaParcela({ parcela, selecionada, bloqueada, aoAlternar }: PropsDaLinha) {
  const { parcelaId, convenioId, dataDesconto, valor, status, elegivel, motivoInelegibilidade } = parcela;
  return (
    <tr>
      <td>
        <input
          type="checkbox"
          name="parcelaIds"
          aria-label={`Selecionar parcela ${parcelaId}`}
          checked={selecionada}
          disabled={!elegivel || bloqueada}
          onChange={() => aoAlternar(parcelaId)}
        />
      </td>
      <td>{parcelaId}</td>
      <td>{convenioId}</td>
      <td>{formatarData(dataDesconto)}</td>
      <td className="numero">{formatarMoeda(valor)}</td>
      <td>{descreverStatus(status)}</td>
      <td>{elegivel ? 'Elegível' : `Inelegível: ${descreverMotivo(motivoInelegibilidade)}`}</td>
    </tr>
  );
}
