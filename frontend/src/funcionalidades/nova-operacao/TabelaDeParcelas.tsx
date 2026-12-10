import { useId } from 'react';
import type { Parcela } from '../../api/agenda';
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
      {/* Recebe o foco para rolar pelo teclado em telas estreitas. */}
      <div className="tabela-rolavel" role="region" aria-label="Tabela de parcelas" tabIndex={0}>
        <table>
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
        </table>
      </div>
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
