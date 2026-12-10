import { Link } from 'react-router';
import { Pagina } from '../../componentes/Pagina';
import { useOperacoes } from './consultas';
import { ResultadoDaConsulta } from './ResultadoDaConsulta';
import { TabelaDeOperacoes } from './TabelaDeOperacoes';

export function PaginaOperacoes() {
  const consulta = useOperacoes();
  return (
    <Pagina titulo="Operações">
      <ResultadoDaConsulta consulta={consulta} carregando="Carregando as operações...">
        {(operacoes) => (operacoes.length === 0 ? <PainelVazio /> : <TabelaDeOperacoes operacoes={operacoes} />)}
      </ResultadoDaConsulta>
    </Pagina>
  );
}

function PainelVazio() {
  return <p>Nenhuma operação encontrada. <Link to="/operacoes/nova">Criar uma operação</Link></p>;
}
