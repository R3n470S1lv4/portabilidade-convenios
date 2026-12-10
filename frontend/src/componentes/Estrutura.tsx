import { NavLink, Outlet } from 'react-router';
import { useFocoNoTitulo } from './useFocoNoTitulo';

/** Cabeçalho com o menu, comum a todas as páginas. */
export function Estrutura() {
  useFocoNoTitulo();
  return (
    <>
      <header className="cabecalho">
        <p className="cabecalho-marca">Portabilidade de Convênios</p>
        <nav aria-label="Principal" className="menu">
          <NavLink to="/operacoes" end>Operações</NavLink>
          <NavLink to="/operacoes/nova">Nova operação</NavLink>
          <NavLink to="/autorizacoes">Autorizações</NavLink>
        </nav>
      </header>
      <Outlet />
    </>
  );
}
