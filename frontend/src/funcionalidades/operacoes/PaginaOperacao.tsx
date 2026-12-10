import { Link, useParams } from 'react-router';
import { ErroDaApi } from '../../api/erros';
import { Pagina } from '../../componentes/Pagina';
import { validarIdentificador } from '../../identificador';
import { useOperacao } from './consultas';
import { DetalheDaOperacao } from './DetalheDaOperacao';
import { ResultadoDaConsulta } from './ResultadoDaConsulta';

export function PaginaOperacao() {
  const { id = '' } = useParams();
  // O endereço pode trazer qualquer texto; o que não é um identificador não chega à API.
  const ehIdentificador = validarIdentificador(id) === null;
  return (
    <Pagina titulo="Detalhe da operação">
      {ehIdentificador ? <OperacaoConsultada id={id} /> : <OperacaoNaoEncontrada />}
    </Pagina>
  );
}

function OperacaoConsultada({ id }: { readonly id: string }) {
  const consulta = useOperacao(id);
  const { data, error } = consulta;
  if (data === undefined && error instanceof ErroDaApi && error.codigo === 'OPERACAO_NAO_ENCONTRADA') {
    return <OperacaoNaoEncontrada />;
  }
  return (
    <ResultadoDaConsulta consulta={consulta} carregando="Carregando a operação...">
      {(operacao) => <DetalheDaOperacao operacao={operacao} />}
    </ResultadoDaConsulta>
  );
}

function OperacaoNaoEncontrada() {
  return (
    <div role="alert" className="aviso aviso-erro">
      <p>Esta operação não foi encontrada.</p>
      <Link to="/operacoes">Ver as operações</Link>
    </div>
  );
}
