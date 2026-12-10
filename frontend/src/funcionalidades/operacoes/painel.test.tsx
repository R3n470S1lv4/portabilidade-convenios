import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { HttpResponse } from 'msw';
import { afterEach, describe, expect, it } from 'vitest';
import { MENSAGEM_SERVIDOR_INACESSIVEL } from '../../api/erros';
import {
  NO_PAINEL, naoResponder, PENDENTE, responderOperacao, responderPainel, restaurarRelogio, simularOperacao, simularPainel,
  simularRelogio,
} from '../../testes/operacoes';
import { renderizarAplicacao } from '../../testes/renderizarAplicacao';
import { responderProblema } from '../../testes/servidor';
import { obterTexto } from '../../testes/texto';

const AVISO = /^Não foi possível atualizar/;
const falhar = () => HttpResponse.error();
const CONFIRMADA = { ...NO_PAINEL, status: 'CONFIRMADA', situacaoAcompanhamento: 'ENCERRADO' } as const;

const esperarLinha = async (id: string) => {
  const link = await screen.findByRole('link', { name: id });
  const linha = link.closest('tr');
  if (!linha) {
    throw new Error(`${id} não está em uma tabela.`);
  }
  return linha;
};

const obterCelulas = (linha: HTMLElement) =>
  within(linha).getAllByRole('cell').map(obterTexto);

describe('painel de operações', () => {
  it('mostra os dados de cada operação, na ordem recebida', async () => {
    simularPainel(responderPainel({ ...NO_PAINEL, id: 'OP-2' }, CONFIRMADA));
    renderizarAplicacao('/operacoes');

    expect(obterCelulas(await esperarLinha('OP-2'))).toEqual(
      ['OP-2', 'BEN-1', '2', 'R$ 1.250,30', 'Pendente', '01/03/2026, 12:30'],
    );
    expect(screen.getAllByRole('link', { name: /^OP-/ }).map(({ textContent }) => textContent)).toEqual(['OP-2', 'OP-1']);
  });

  it('o identificador abre o detalhe', async () => {
    simularPainel(responderPainel(CONFIRMADA));
    const consultas = simularOperacao(responderOperacao(PENDENTE));
    renderizarAplicacao('/operacoes');

    await userEvent.click(await screen.findByRole('link', { name: 'OP-1' }));

    expect(screen.getByRole('heading', { level: 1, name: 'Detalhe da operação' })).toBeVisible();
    await waitFor(() => expect(consultas).toEqual(['/api/operacoes/OP-1']));
  });

  it.each([
    ['PENDENTE', 'Pendente'],
    ['CONFIRMADA', 'Confirmada'],
    ['REJEITADA', 'Rejeitada'],
  ] as const)('o status %s aparece em texto, não só em cor', async (status, texto) => {
    simularPainel(responderPainel({ ...NO_PAINEL, status }));
    renderizarAplicacao('/operacoes');

    expect(within(await esperarLinha('OP-1')).getByText(texto)).toBeVisible();
  });

  it.each([
    ['FALHA_INTEGRACAO', ['Com falha de integração']],
    ['EM_ANALISE_PROLONGADA', ['Em análise na Central']],
    ['AUTOMATICO', []],
    ['NOVA_TENTATIVA', []],
  ] as const)('em %s, as etiquetas são %j', async (situacaoAcompanhamento, etiquetas) => {
    simularPainel(responderPainel({ ...NO_PAINEL, situacaoAcompanhamento }));
    renderizarAplicacao('/operacoes');

    const linha = await esperarLinha('OP-1');

    const presentes = ['Com falha de integração', 'Em análise na Central'].filter((texto) => within(linha).queryByText(texto));
    expect(presentes).toEqual(etiquetas);
  });

  it('CA-05.5: vazio, mostra mensagem e link para nova operação', async () => {
    simularPainel(responderPainel());
    renderizarAplicacao('/operacoes');

    expect(await screen.findByText(/Nenhuma operação/)).toBeVisible();
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Criar uma operação' })).toHaveAttribute('href', '/operacoes/nova');
  });

  it('avisa que está carregando', async () => {
    const consultas = simularPainel(naoResponder);
    renderizarAplicacao('/operacoes');

    expect(screen.getByRole('status')).toHaveTextContent('Carregando as operações...');
    // Se o teste terminasse antes, a consulta gastaria a primeira resposta do teste seguinte.
    await waitFor(() => expect(consultas).toHaveLength(1));
  });

  it('no erro inicial, "Tentar de novo" consulta outra vez e não perde o foco', async () => {
    simularPainel(falhar, responderPainel(CONFIRMADA));
    renderizarAplicacao('/operacoes');
    expect(await screen.findByRole('alert')).toHaveTextContent(MENSAGEM_SERVIDOR_INACESSIVEL);
    expect(screen.queryByText(/Carregando/)).not.toBeInTheDocument();

    await userEvent.click(screen.getByRole('button', { name: 'Tentar de novo' }));

    await esperarLinha('OP-1');
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
    expect(document.body).not.toHaveFocus();
  });

  it('mostra a explicação do backend', async () => {
    simularPainel(() => responderProblema(500, { codigo: 'ERRO_INTERNO', detail: 'Erro inesperado.' }));
    renderizarAplicacao('/operacoes');

    expect(await screen.findByRole('alert')).toHaveTextContent('Erro inesperado.');
  });

  describe('atualização', () => {
    afterEach(restaurarRelogio);

    it('a cada 2 s enquanto alguma estiver pendente; depois para', async () => {
      const relogio = simularRelogio();
      simularPainel(responderPainel({ ...CONFIRMADA, id: 'OP-2' }, NO_PAINEL), responderPainel({ ...CONFIRMADA, id: 'OP-2' }, CONFIRMADA));
      renderizarAplicacao('/operacoes');
      const linha = await esperarLinha('OP-1');
      await relogio.avancar(1999);
      expect(relogio.contarChamadas()).toBe(1);

      await relogio.avancar(1);

      expect(await within(linha).findByText('Confirmada')).toBeVisible();
      await relogio.avancar(10_000);
      expect(relogio.contarChamadas()).toBe(2);
    });

    it('a falha mantém os dados, avisa e continua tentando', async () => {
      const relogio = simularRelogio();
      simularPainel(responderPainel(NO_PAINEL), falhar, responderPainel(CONFIRMADA));
      renderizarAplicacao('/operacoes');
      const linha = await esperarLinha('OP-1');

      await relogio.avancar(2000);
      expect(await screen.findByText(AVISO)).toBeVisible();
      expect(linha).toBeVisible();
      expect(screen.queryByRole('alert')).not.toBeInTheDocument();

      await relogio.avancar(2000);
      expect(await within(linha).findByText('Confirmada')).toBeVisible();
      expect(screen.queryByText(AVISO)).not.toBeInTheDocument();
    });

    it('ao voltar à tela, a falha em atualizar dados já finais também é repetida', async () => {
      const relogio = simularRelogio();
      simularPainel(responderPainel(CONFIRMADA), falhar, responderPainel(CONFIRMADA));
      renderizarAplicacao('/operacoes');
      await esperarLinha('OP-1');
      await userEvent.click(screen.getByRole('link', { name: 'Autorizações' }));
      await userEvent.click(screen.getByRole('link', { name: 'Operações' }));
      expect(await screen.findByText(AVISO)).toBeVisible();

      await relogio.avancar(2000);

      await waitFor(() => expect(screen.queryByText(AVISO)).not.toBeInTheDocument());
      await relogio.avancar(10_000);
      expect(relogio.contarChamadas()).toBe(3);
    });

    it('não consulta de novo enquanto a anterior não responde', async () => {
      const relogio = simularRelogio();
      simularPainel(responderPainel(NO_PAINEL), naoResponder);
      renderizarAplicacao('/operacoes');
      await esperarLinha('OP-1');

      await relogio.avancar(20_000);

      expect(relogio.contarChamadas()).toBe(2);
    });

    it('para ao sair da tela', async () => {
      const relogio = simularRelogio();
      simularPainel(responderPainel(NO_PAINEL));
      renderizarAplicacao('/operacoes');
      await esperarLinha('OP-1');

      await userEvent.click(screen.getByRole('link', { name: 'Autorizações' }));
      await relogio.avancar(10_000);

      expect(relogio.contarChamadas()).toBe(1);
    });
  });
});
