import { Link } from 'react-router';
import { Pagina } from './Pagina';

export function PaginaInexistente() {
  return (
    <Pagina titulo="Página não encontrada">
      <p>Não há página neste endereço. <Link to="/operacoes">Ver as operações</Link></p>
    </Pagina>
  );
}
