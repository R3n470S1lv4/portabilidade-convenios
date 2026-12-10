import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { createBrowserRouter } from 'react-router';
import { Aplicacao } from './Aplicacao';
import { rotas } from './rotas';
import './estilo.css';

const raiz = document.getElementById('raiz');
if (!raiz) {
  throw new Error('O index.html não tem o elemento "raiz".');
}

createRoot(raiz).render(
  <StrictMode>
    <Aplicacao roteador={createBrowserRouter(rotas)} />
  </StrictMode>,
);
