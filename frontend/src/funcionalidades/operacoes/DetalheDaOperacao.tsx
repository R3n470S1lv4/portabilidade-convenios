import type { ContaDaOperacao, Operacao, ParcelaDaOperacao } from '../../api/operacoes';
import { TabelaRolavel } from '../../componentes/TabelaRolavel';
import { formatarData, formatarDataHora, formatarMoeda } from '../../formatacao';
import { EtiquetaDeStatus } from './EtiquetaDeStatus';
import { ListaDeDados } from './ListaDeDados';
import { SITUACAO_DA_CONTA } from './textos';
import { Trilha } from './Trilha';

type Props = { readonly operacao: Operacao };

export function DetalheDaOperacao({ operacao }: Props) {
  const { id, beneficiarioId, status, protocolo, motivoRejeicao, criadaEm, valorTotal } = operacao;
  return (
    <>
      {/* O status muda sozinho: a região faz o leitor de tela anunciar. */}
      <div role="status">
        <p>Status: <EtiquetaDeStatus status={status} /></p>
        {status === 'REJEITADA' && (
          <p className="aviso aviso-erro">{`Motivo da rejeição: ${motivoRejeicao ?? 'motivo não informado'}`}</p>
        )}
      </div>
      <ListaDeDados
        dados={[
          ['Identificador', id],
          ['Beneficiário', beneficiarioId],
          ['Protocolo', protocolo ?? 'Não recebido'],
          ['Valor total', formatarMoeda(valorTotal)],
          ['Criada em', formatarDataHora(criadaEm)],
        ]}
      />
      <Parcelas parcelas={operacao.parcelas} />
      <NovaConta conta={operacao.contaRecebimento} />
      <Trilha eventos={operacao.eventos} />
    </>
  );
}

function Parcelas({ parcelas }: { readonly parcelas: readonly ParcelaDaOperacao[] }) {
  return (
    <section>
      <h2>Parcelas</h2>
      <TabelaRolavel rotulo="Tabela de parcelas">
        <thead>
          <tr>
            <th scope="col">Parcela</th>
            <th scope="col">Convênio</th>
            <th scope="col">Data do desconto</th>
            <th scope="col" className="numero">Valor</th>
          </tr>
        </thead>
        <tbody>
          {parcelas.map(({ parcelaId, convenioId, dataDesconto, valor }) => (
            <tr key={parcelaId}>
              <td>{parcelaId}</td>
              <td>{convenioId}</td>
              <td>{formatarData(dataDesconto)}</td>
              <td className="numero">{formatarMoeda(valor)}</td>
            </tr>
          ))}
        </tbody>
      </TabelaRolavel>
    </section>
  );
}

function NovaConta({ conta }: { readonly conta: ContaDaOperacao }) {
  return (
    <section>
      <h2>Nova conta de recebimento</h2>
      <ListaDeDados
        dados={[
          ['Banco', conta.banco],
          ['Agência', conta.agencia],
          ['Conta', conta.contaMascarada],
          ['Situação da conta', SITUACAO_DA_CONTA[conta.situacao]],
        ]}
      />
    </section>
  );
}
