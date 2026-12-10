import { Navigate, type RouteObject } from 'react-router';
import { Estrutura } from './componentes/Estrutura';
import { PaginaInexistente } from './componentes/PaginaInexistente';
import { PaginaAutorizacao } from './funcionalidades/autorizacao/PaginaAutorizacao';
import { PaginaNovaOperacao } from './funcionalidades/nova-operacao/PaginaNovaOperacao';
import { PaginaOperacao } from './funcionalidades/operacoes/PaginaOperacao';
import { PaginaOperacoes } from './funcionalidades/operacoes/PaginaOperacoes';

export const rotas: RouteObject[] = [
  {
    element: <Estrutura />,
    children: [
      { path: '/', element: <Navigate to="/operacoes" replace /> },
      { path: '/operacoes', element: <PaginaOperacoes /> },
      { path: '/operacoes/nova', element: <PaginaNovaOperacao /> },
      { path: '/operacoes/:id', element: <PaginaOperacao /> },
      { path: '/autorizacoes', element: <PaginaAutorizacao /> },
      { path: '*', element: <PaginaInexistente /> },
    ],
  },
];
