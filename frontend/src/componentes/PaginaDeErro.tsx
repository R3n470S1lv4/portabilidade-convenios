import { Link } from 'react-router';
import { Pagina } from './Pagina';

/** Mostrada quando uma página falha ao renderizar. O React Router registra o erro no console. */
export function PaginaDeErro() {
  return (
    <Pagina titulo="Algo deu errado">
      <p role="alert" className="aviso aviso-erro">Não foi possível mostrar esta página.</p>
      <p><Link to="/operacoes">Voltar ao início</Link></p>
    </Pagina>
  );
}
