import { render } from '@testing-library/react';
import { createMemoryRouter } from 'react-router';
import { Aplicacao } from '../Aplicacao';
import { rotas } from '../rotas';

export function renderizarAplicacao(endereco: string) {
  const roteador = createMemoryRouter(rotas, { initialEntries: [endereco] });
  render(<Aplicacao roteador={roteador} />);
  return roteador;
}
