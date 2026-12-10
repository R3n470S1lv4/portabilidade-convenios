import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it } from 'vitest';
import { renderizarAplicacao } from './testes/renderizarAplicacao';

const obterMenu = () => within(screen.getByRole('navigation', { name: 'Principal' }));

describe('rotas', () => {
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
});
