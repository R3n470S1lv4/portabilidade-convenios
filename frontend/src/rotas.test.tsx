import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { PENDENTE, responderOperacao, responderPainel, simularOperacao, simularPainel } from './testes/operacoes';
import { renderizarAplicacao } from './testes/renderizarAplicacao';
import { servidor } from './testes/servidor';

const obterMenu = () => within(screen.getByRole('navigation', { name: 'Principal' }));

describe('rotas', () => {
  beforeEach(() => {
    simularPainel(responderPainel());
    simularOperacao(responderOperacao(PENDENTE));
  });

  it.each([
    ['/', 'Operações'],
    ['/operacoes', 'Operações'],
    ['/operacoes/123', 'Detalhe da operação'],
    ['/operacoes/nova', 'Nova operação'],
    ['/autorizacoes', 'Registrar autorização'],
    ['/nao-existe', 'Página não encontrada'],
    ['/operacoes/123/nao-existe', 'Página não encontrada'],
  ])('%s mostra "%s", com o menu', (endereco, titulo) => {
    renderizarAplicacao(endereco);

    expect(screen.getByRole('heading', { level: 1, name: titulo })).toBeVisible();
    expect(document.title).toBe(`${titulo} | Portabilidade de Convênios`);
    expect(obterMenu().getAllByRole('link')).toHaveLength(3);
  });

  it.each([
    ['/', 'Operações'],
    ['/operacoes/nova', 'Nova operação'],
    ['/autorizacoes', 'Autorizações'],
  ])('em %s, o menu indica só "%s" como página atual', (endereco, item) => {
    renderizarAplicacao(endereco);

    const atuais = obterMenu().getAllByRole('link').filter((link) => link.hasAttribute('aria-current'));

    expect(atuais.map((link) => link.textContent)).toEqual([item]);
  });

  it('navega pelo menu', async () => {
    renderizarAplicacao('/');

    await userEvent.click(obterMenu().getByRole('link', { name: 'Autorizações' }));

    expect(screen.getByRole('heading', { level: 1, name: 'Registrar autorização' })).toBeVisible();
  });

  it('navegar leva o foco ao título da página', async () => {
    renderizarAplicacao('/operacoes');

    await userEvent.click(obterMenu().getByRole('link', { name: 'Autorizações' }));

    expect(screen.getByRole('heading', { level: 1, name: 'Registrar autorização' })).toHaveFocus();
  });

  it.each(['/', '/operacoes'])('a carga inicial de %s não move o foco', (endereco) => {
    renderizarAplicacao(endereco);

    expect(document.body).toHaveFocus();
  });

  describe('erro ao renderizar a página', () => {
    beforeEach(() => {
      // O React e o React Router registram o erro no console.
      vi.spyOn(console, 'error').mockImplementation(() => {});
    });
    afterEach(() => vi.restoreAllMocks());

    it('mostra uma página em português, com o menu, e permite voltar ao início', async () => {
      servidor.use(http.post('/api/autorizacoes', () => HttpResponse.json(null, { status: 201 })));
      renderizarAplicacao('/autorizacoes');
      await userEvent.type(screen.getByLabelText('Beneficiário'), 'BEN-1');
      await userEvent.type(screen.getByLabelText('Convênio'), 'CONV-1{Enter}');

      expect(await screen.findByRole('heading', { level: 1, name: 'Algo deu errado' })).toBeVisible();
      expect(screen.getByRole('alert')).toBeVisible();
      expect(obterMenu().getAllByRole('link')).toHaveLength(3);

      await userEvent.click(screen.getByRole('link', { name: 'Voltar ao início' }));

      expect(screen.getByRole('heading', { level: 1, name: 'Operações' })).toBeVisible();
    });
  });
});
