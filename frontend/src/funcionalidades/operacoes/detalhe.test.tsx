import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { HttpResponse } from 'msw';
import { afterEach, describe, expect, it } from 'vitest';
import type { Operacao } from '../../api/operacoes';
import { MENSAGEM_SERVIDOR_INACESSIVEL } from '../../api/erros';
import {
  CONFIRMADA, criarEvento, naoResponder, PENDENTE, REJEITADA, responderOperacao, responderPainel, restaurarRelogio,
  simularOperacao, simularPainel, simularRelogio,
} from '../../testes/operacoes';
import { renderizarAplicacao } from '../../testes/renderizarAplicacao';
import { responderProblema } from '../../testes/servidor';
import { obterTexto } from '../../testes/texto';

const falhar = () => HttpResponse.error();
const naoEncontrar = () =>
  responderProblema(404, { codigo: 'OPERACAO_NAO_ENCONTRADA', detail: 'Texto do backend.' });
const AVISO = /^Não foi possível atualizar/;

async function abrir(operacao: Operacao) {
  simularOperacao(responderOperacao(operacao));
  renderizarAplicacao('/operacoes/OP-1');
  await screen.findByRole('heading', { name: 'Trilha' });
}

/** Valor que acompanha o termo na lista de dados. */
const obterDado = (termo: string) => obterTexto(screen.getByText(termo, { selector: 'dt' }).nextElementSibling);
const obterEventos = () =>
  within(screen.getByRole('list', { name: 'Trilha' })).getAllByRole('listitem').map(obterTexto);

describe('detalhe da operação', () => {
  afterEach(restaurarRelogio);

  it('mostra os dados, o protocolo e as parcelas', async () => {
    await abrir(CONFIRMADA);

    expect(screen.getByText('Confirmada')).toBeVisible();
    expect(obterDado('Identificador')).toBe('OP-1');
    expect(obterDado('Beneficiário')).toBe('BEN-1');
    expect(obterDado('Protocolo')).toBe('PROT-7');
    expect(obterDado('Valor total')).toBe('R$ 1.250,30');
    expect(obterDado('Criada em')).toBe('01/03/2026, 12:30');
    const [, ...parcelas] = within(screen.getByRole('table')).getAllByRole('row');
    expect(parcelas.map((linha) => within(linha).getAllByRole('cell').map(obterTexto))).toEqual([
      ['P1', 'CONV-1', '31/12/2026', 'R$ 1.250,10'],
      ['P2', 'CONV-2', '31/01/2027', 'R$ 0,20'],
    ]);
  });

  it('sem protocolo, diz que não foi recebido', async () => {
    await abrir(PENDENTE);

    expect(obterDado('Protocolo')).toBe('Não recebido');
  });

  it.each([
    ['PENDENTE', PENDENTE, 'Solicitada'],
    ['CONFIRMADA', CONFIRMADA, 'Vigente'],
    ['REJEITADA', REJEITADA, 'Não aplicada'],
  ])('CA-04.7: em %s, mostra só a conta nova, mascarada, com a situação', async (_, operacao, situacao) => {
    await abrir(operacao);

    expect(obterDado('Banco')).toBe('001');
    expect(obterDado('Agência')).toBe('1234-5');
    expect(screen.getAllByText('Conta', { selector: 'dt' })).toHaveLength(1);
    expect(obterDado('Conta')).toBe('****89');
    expect(obterDado('Situação da conta')).toBe(situacao);
  });

  describe('CA-06.1: rejeição', () => {
    it.each([
      ['com motivo', 'Parcela já liquidada', 'Motivo da rejeição: Parcela já liquidada'],
      ['sem motivo', null, 'Motivo da rejeição: motivo não informado'],
    ])('%s', async (_, motivoRejeicao, texto) => {
      await abrir({ ...REJEITADA, motivoRejeicao });

      expect(screen.getByText(texto)).toBeVisible();
    });

    it.each([PENDENTE, CONFIRMADA])('não há motivo em $status', async (operacao) => {
      await abrir(operacao);

      expect(screen.queryByText(/Motivo da rejeição/)).not.toBeInTheDocument();
    });
  });

  describe('trilha', () => {
    it('CA-05.1: mostra os eventos em ordem, com data, mudança de status e detalhe', async () => {
      await abrir({
        ...CONFIRMADA,
        eventos: [
          criarEvento({ statusNovo: 'PENDENTE' }),
          criarEvento({ ocorridoEm: '2026-03-01T15:31:00Z', tipo: 'PROTOCOLO_RECEBIDO', detalhe: 'PROT-7' }),
          criarEvento({
            ocorridoEm: '2026-03-01T15:32:00Z', tipo: 'CONFIRMADA', statusAnterior: 'PENDENTE', statusNovo: 'CONFIRMADA',
          }),
          criarEvento({ ocorridoEm: '2026-03-01T15:32:00Z', tipo: 'CONTA_ATUALIZADA' }),
        ],
      });

      const eventos = obterEventos();

      expect(eventos).toHaveLength(4);
      expect(eventos[0]).toMatch(/01\/03\/2026, 12:30.*Operação solicitada.*Status: Pendente/);
      expect(eventos[1]).toMatch(/01\/03\/2026, 12:31.*Protocolo recebido.*PROT-7/);
      expect(eventos[1]).not.toContain('Status');
      expect(eventos[2]).toMatch(/01\/03\/2026, 12:32.*Operação confirmada.*Status: de Pendente para Confirmada/);
      expect(eventos[3]).toMatch(/Conta de recebimento atualizada/);
    });

    it('os segundos distinguem os eventos do mesmo minuto', async () => {
      await abrir({
        ...PENDENTE,
        eventos: [
          criarEvento({ ocorridoEm: '2026-03-01T15:31:05Z', tipo: 'FALHA_INTEGRACAO', tipoFalha: 'TIMEOUT' }),
          criarEvento({ ocorridoEm: '2026-03-01T15:31:40Z', tipo: 'FALHA_INTEGRACAO', tipoFalha: 'TIMEOUT' }),
        ],
      });

      expect(obterEventos()).toEqual([
        expect.stringContaining('01/03/2026, 12:31:05'),
        expect.stringContaining('01/03/2026, 12:31:40'),
      ]);
    });

    it.each([
      ['INDISPONIBILIDADE', 'Central indisponível'],
      ['TIMEOUT', 'Tempo de resposta esgotado'],
      ['RESPOSTA_INESPERADA', 'Resposta inesperada da Central'],
      ['RECUSA_TECNICA', 'Recusa técnica da Central'],
    ] as const)('CA-05.3: a falha %s aparece em português', async (tipoFalha, texto) => {
      await abrir({ ...PENDENTE, eventos: [criarEvento({ tipo: 'FALHA_INTEGRACAO', tipoFalha })] });

      expect(obterEventos()[0]).toMatch(new RegExp(`Falha de integração.*Tipo da falha: ${texto}`));
    });

    it.each([
      ['TENTATIVAS_ESGOTADAS', 'Tentativas automáticas esgotadas'],
      ['ACOMPANHAMENTO_PAUSADO', 'Acompanhamento automático pausado'],
      ['NOVA_TENTATIVA', 'Nova tentativa'],
      ['REJEITADA', 'Operação rejeitada'],
    ] as const)('o evento %s aparece em português', async (tipo, texto) => {
      await abrir({ ...PENDENTE, eventos: [criarEvento({ tipo })] });

      expect(obterEventos()[0]).toContain(texto);
    });
  });

  it('avisa que está carregando', async () => {
    const consultas = simularOperacao(naoResponder);
    renderizarAplicacao('/operacoes/OP-1');

    expect(screen.getByText('Carregando a operação...').closest('[role=status]')).not.toBeNull();
    // Se o teste terminasse antes, a consulta gastaria a primeira resposta do teste seguinte.
    await waitFor(() => expect(consultas).toHaveLength(1));
  });

  it('no erro inicial, permite tentar de novo', async () => {
    simularOperacao(falhar, responderOperacao(CONFIRMADA));
    renderizarAplicacao('/operacoes/OP-1');
    expect(await screen.findByRole('alert')).toHaveTextContent(MENSAGEM_SERVIDOR_INACESSIVEL);

    await userEvent.click(screen.getByRole('button', { name: 'Tentar de novo' }));

    expect(await screen.findByText('Confirmada')).toBeVisible();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('404 tem mensagem própria, sem tentar de novo', async () => {
    simularOperacao(naoEncontrar);
    simularPainel(responderPainel());
    renderizarAplicacao('/operacoes/OP-1');

    expect(await screen.findByRole('alert')).toHaveTextContent('Esta operação não foi encontrada.');
    expect(screen.queryByRole('button', { name: 'Tentar de novo' })).not.toBeInTheDocument();
    await userEvent.click(screen.getByRole('link', { name: 'Ver as operações' }));
    expect(screen.getByRole('heading', { level: 1, name: 'Operações' })).toBeVisible();
  });

  it('se a nova tentativa der 404, o foco não se perde', async () => {
    simularOperacao(falhar, naoEncontrar);
    renderizarAplicacao('/operacoes/OP-1');
    (await screen.findByRole('button', { name: 'Tentar de novo' })).focus();

    await userEvent.keyboard('{Enter}');

    expect(await screen.findByText('Esta operação não foi encontrada.')).toBeVisible();
    expect(document.body).not.toHaveFocus();
  });

  it.each(['a%2Fb', '..%2Fautorizacoes', 'a%20b', '%C3%A9', 'x'.repeat(51)])(
    'o identificador inválido %s não chega à API', async (id) => {
      const relogio = simularRelogio();
      renderizarAplicacao(`/operacoes/${id}`);

      expect(screen.getByRole('alert')).toHaveTextContent('Esta operação não foi encontrada.');
      expect(relogio.contarChamadas()).toBe(0);
    },
  );

  describe('atualização', () => {
    it('CA-04.5: muda de pendente para confirmada sem recarregar e para de consultar', async () => {
      const relogio = simularRelogio();
      simularOperacao(responderOperacao(PENDENTE), responderOperacao(CONFIRMADA));
      renderizarAplicacao('/operacoes/OP-1');
      expect(await screen.findByText('Pendente')).toBeVisible();
      await relogio.avancar(1999);
      expect(relogio.contarChamadas()).toBe(1);

      await relogio.avancar(1);

      expect(await screen.findByText('Confirmada')).toBeVisible();
      expect(obterDado('Situação da conta')).toBe('Vigente');
      await relogio.avancar(10_000);
      expect(relogio.contarChamadas()).toBe(2);
    });

    it('um erro definitivo mantém os dados, é explicado e encerra as tentativas', async () => {
      const relogio = simularRelogio();
      simularOperacao(responderOperacao(PENDENTE), naoEncontrar);
      renderizarAplicacao('/operacoes/OP-1');
      await screen.findByText('Pendente');

      await relogio.avancar(2000);

      expect(await screen.findByText(AVISO)).toHaveTextContent('Não foi possível atualizar. Texto do backend.');
      expect(screen.getByText('Pendente')).toBeVisible();
      await relogio.avancar(10_000);
      expect(relogio.contarChamadas()).toBe(2);
    });

    it.each([
      ['de rede', falhar],
      ['5xx', () => responderProblema(500, { codigo: 'ERRO_INTERNO', detail: 'Erro inesperado.' })],
    ])('a falha %s mantém os dados, avisa e continua tentando', async (_, falha) => {
      const relogio = simularRelogio();
      simularOperacao(responderOperacao(PENDENTE), falha, responderOperacao(CONFIRMADA));
      renderizarAplicacao('/operacoes/OP-1');
      await screen.findByText('Pendente');

      await relogio.avancar(2000);
      expect(await screen.findByText(AVISO)).toBeVisible();
      expect(screen.getByText('Pendente')).toBeVisible();

      await relogio.avancar(2000);
      expect(await screen.findByText('Confirmada')).toBeVisible();
      expect(screen.queryByText(AVISO)).not.toBeInTheDocument();
    });

    it('não consulta de novo enquanto a anterior não responde', async () => {
      const relogio = simularRelogio();
      simularOperacao(responderOperacao(PENDENTE), naoResponder);
      renderizarAplicacao('/operacoes/OP-1');
      await screen.findByText('Pendente');

      await relogio.avancar(20_000);

      expect(relogio.contarChamadas()).toBe(2);
    });
  });
});
