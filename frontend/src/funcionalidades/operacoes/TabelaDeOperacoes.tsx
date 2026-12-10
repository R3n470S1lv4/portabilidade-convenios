import { Link } from 'react-router';
import type { OperacaoDoPainel } from '../../api/operacoes';
import { TabelaRolavel } from '../../componentes/TabelaRolavel';
import { formatarDataHora, formatarMoeda } from '../../formatacao';
import { EtiquetaDeStatus } from './EtiquetaDeStatus';
import { ALERTA_DO_ACOMPANHAMENTO } from './textos';

type Props = { readonly operacoes: readonly OperacaoDoPainel[] };

export function TabelaDeOperacoes({ operacoes }: Props) {
  return (
    <TabelaRolavel rotulo="Tabela de operações">
      <thead>
        <tr>
          <th scope="col">Operação</th>
          <th scope="col">Beneficiário</th>
          <th scope="col" className="numero">Parcelas</th>
          <th scope="col" className="numero">Valor total</th>
          <th scope="col">Status</th>
          <th scope="col">Criada em</th>
        </tr>
      </thead>
      <tbody>
        {operacoes.map((operacao) => <LinhaDaOperacao key={operacao.id} operacao={operacao} />)}
      </tbody>
    </TabelaRolavel>
  );
}

function LinhaDaOperacao({ operacao }: { readonly operacao: OperacaoDoPainel }) {
  const { id, beneficiarioId, quantidadeParcelas, valorTotal, status, situacaoAcompanhamento, criadaEm } = operacao;
  const alerta = ALERTA_DO_ACOMPANHAMENTO[situacaoAcompanhamento];
  return (
    <tr>
      <td><Link to={`/operacoes/${encodeURIComponent(id)}`}>{id}</Link></td>
      <td>{beneficiarioId}</td>
      <td className="numero">{quantidadeParcelas}</td>
      <td className="numero">{formatarMoeda(valorTotal)}</td>
      <td>
        <div className="etiquetas">
          <EtiquetaDeStatus status={status} />
          {alerta !== undefined && <span className="etiqueta etiqueta-alerta">{alerta}</span>}
        </div>
      </td>
      <td>{formatarDataHora(criadaEm)}</td>
    </tr>
  );
}
