import { act, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';
import { MENSAGEM_SERVIDOR_INACESSIVEL } from '../../api/erros';
import { responderAgenda, simularAgenda } from '../../testes/novaOperacao';
import { renderizarAplicacao } from '../../testes/renderizarAplicacao';
import { responderProblema, servidor } from '../../testes/servidor';

const AUTORIZACAO = {
  autorizacaoId: 'AUT-9',
  beneficiarioId: 'BEN-1',
  convenioId: 'CONV-1',
  registradaEm: '2026-03-01T12:00:00Z',
};

const responderSucesso = (status: number) => HttpResponse.json(AUTORIZACAO, { status });

/** Responde na ordem dada e repete a última. Devolve os pedidos recebidos. */
function simularApi(...respostas: (() => Response | Promise<Response>)[]): unknown[] {
  const pedidos: unknown[] = [];
  servidor.use(http.post('/api/autorizacoes', async ({ request }) => {
    const responder = respostas[Math.min(pedidos.length, respostas.length - 1)];
    pedidos.push(await request.json());
    return responder?.();
  }));
  return pedidos;
}

const campoBeneficiario = () => screen.getByLabelText('Beneficiário');
const campoConvenio = () => screen.getByLabelText('Convênio');
const botaoRegistrar = () => screen.getByRole('button', { name: 'Registrar autorização' });

async function preencherEEnviar(beneficiario = 'BEN-1', convenio = 'CONV-1') {
  renderizarAplicacao('/autorizacoes');
  const usuario = userEvent.setup();
  if (beneficiario) await usuario.type(campoBeneficiario(), beneficiario);
  await usuario.type(campoConvenio(), convenio);
  await usuario.click(botaoRegistrar());
  return usuario;
}

describe('tela de autorização', () => {
  it('CA-01.1: registra e mostra o identificador, com o link para a nova operação', async () => {
    simularAgenda(responderAgenda());
    const pedidos = simularApi(() => responderSucesso(201));

    const usuario = await preencherEEnviar('  BEN-1 ', ' CONV-1  ');

    expect(await screen.findByText('AUT-9')).toBeVisible();
    expect(screen.getByRole('status')).toHaveTextContent('Autorização registrada');
    expect(pedidos).toEqual([{ beneficiarioId: 'BEN-1', convenioId: 'CONV-1' }]);

    const link = screen.getByRole('link', { name: 'Criar operação para BEN-1' });
    expect(link).toHaveAttribute('href', '/operacoes/nova?beneficiario=BEN-1');
    await usuario.click(link);
    expect(screen.getByRole('heading', { level: 1, name: 'Nova operação' })).toBeVisible();
  });

  it('CA-01.2: diz que já existia e mostra o identificador', async () => {
    simularApi(() => responderSucesso(200));

    await preencherEEnviar();

    expect(await screen.findByText('AUT-9')).toBeVisible();
    expect(screen.getByRole('status')).toHaveTextContent('Esta autorização já existia');
  });

  it.each([
    ['vazio', ''],
    ['só espaços', '   '],
    ['com barra', 'a/b'],
  ])('CA-01.3: campo %s é apontado e a API não é chamada', async (_caso, digitado) => {
    const pedidos = simularApi(() => responderSucesso(201));

    await preencherEEnviar(digitado);

    expect(campoBeneficiario()).toBeInvalid();
    expect(campoBeneficiario()).toHaveAccessibleDescription(/Preencha|Use até 50/);
    expect(campoBeneficiario()).toHaveFocus();
    expect(campoConvenio()).toBeValid();
    expect(pedidos).toEqual([]);
  });

  it('CA-01.3: aponta os dois campos e limpa o erro do que for corrigido', async () => {
    simularApi(() => responderSucesso(201));
    const usuario = await preencherEEnviar(' ', ' ');
    expect(campoBeneficiario()).toBeInvalid();
    expect(campoConvenio()).toBeInvalid();

    await usuario.type(campoBeneficiario(), 'BEN-1');

    expect(campoBeneficiario()).toBeValid();
    expect(campoConvenio()).toBeInvalid();
  });

  it('CA-01.3: o erro 400 do backend aparece no campo', async () => {
    const campos = [{ campo: 'convenioId', mensagem: 'não é aceito' }];
    simularApi(() => responderProblema(400, { codigo: 'VALIDACAO', detail: 'Confira os dados.', campos }));

    await preencherEEnviar();

    await waitFor(() => expect(campoConvenio()).toHaveAccessibleDescription('não é aceito'));
    expect(campoConvenio()).toHaveFocus();
    expect(campoBeneficiario()).toBeValid();
    // Só o erro do campo é anunciado: a mensagem geral seria repetição.
    expect(screen.getAllByRole('alert').map((alerta) => alerta.textContent)).toEqual(['não é aceito']);
    expect(botaoRegistrar()).toBeEnabled();
  });

  it('com o foco já no campo, cada envio inválido anuncia o erro de novo', async () => {
    renderizarAplicacao('/autorizacoes');
    await userEvent.click(campoBeneficiario());

    await userEvent.keyboard('{Enter}');
    const [primeiro] = screen.getAllByRole('alert');
    expect(primeiro).toHaveTextContent('Preencha este campo.');
    await userEvent.keyboard('{Enter}');

    const [segundo] = screen.getAllByRole('alert');
    expect(segundo).toHaveTextContent('Preencha este campo.');
    // Um alerta só é lido ao entrar na página, então precisa ser outro elemento.
    expect(segundo).not.toBe(primeiro);
  });

  it('o campo recebe o foco já marcado como inválido e com a descrição', async () => {
    renderizarAplicacao('/autorizacoes');
    let aoFocar: unknown;
    campoBeneficiario().addEventListener('focus', ({ currentTarget }) => {
      const campo = currentTarget as HTMLInputElement;
      aoFocar = {
        invalido: campo.getAttribute('aria-invalid'),
        descrito: campo.hasAttribute('aria-describedby'),
      };
    });

    await userEvent.click(botaoRegistrar());

    expect(aoFocar).toEqual({ invalido: 'true', descrito: true });
  });

  it('o erro 400 sem campo conhecido aparece como mensagem geral', async () => {
    simularApi(() => responderProblema(400, { codigo: 'VALIDACAO', detail: 'Confira os dados.', campos: [] }));

    await preencherEEnviar();

    expect(await screen.findByRole('alert')).toHaveTextContent('Confira os dados.');
    expect(botaoRegistrar()).toBeEnabled();
  });

  it.each([
    ['502', () => responderProblema(502, { codigo: 'CENTRAL_RESPOSTA_INESPERADA', detail: 'Inesperada.' }), 'Inesperada.'],
    ['503', () => responderProblema(503, { codigo: 'CENTRAL_INDISPONIVEL', detail: 'Indisponível.' }), 'Indisponível.'],
    ['504', () => responderProblema(504, { codigo: 'CENTRAL_TIMEOUT', detail: 'Demorou.' }), 'Demorou.'],
    ['servidor desligado', () => HttpResponse.error(), MENSAGEM_SERVIDOR_INACESSIVEL],
  ])('CA-01.4: %s mostra a mensagem, mantém o digitado e permite tentar de novo', async (_caso, falha, mensagem) => {
    const pedidos = simularApi(falha, () => responderSucesso(201));
    const usuario = await preencherEEnviar();

    expect(await screen.findByRole('alert')).toHaveTextContent(mensagem);
    expect(campoBeneficiario()).toHaveValue('BEN-1');
    expect(campoConvenio()).toHaveValue('CONV-1');

    await usuario.click(screen.getByRole('button', { name: 'Tentar de novo' }));

    expect(await screen.findByText('AUT-9')).toBeVisible();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
    expect(pedidos).toHaveLength(2);
    expect(pedidos[1]).toEqual(pedidos[0]);
  });

  it('um envio inválido apaga o resultado do anterior', async () => {
    simularApi(() => responderSucesso(201));
    const usuario = await preencherEEnviar();
    await screen.findByText('AUT-9');

    await usuario.clear(campoConvenio());
    await usuario.click(botaoRegistrar());

    expect(screen.queryByText('AUT-9')).not.toBeInTheDocument();
  });

  it('não permite um segundo envio enquanto o primeiro não termina, e avisa que está enviando', async () => {
    const resposta = Promise.withResolvers<Response>();
    const pedidos = simularApi(() => resposta.promise);
    const usuario = await preencherEEnviar();

    expect(await screen.findByRole('button', { name: 'Registrando...' })).toBeDisabled();
    expect(screen.getByRole('status')).toHaveTextContent('Registrando...');
    await usuario.type(campoConvenio(), 'x{Enter}');
    expect(campoConvenio()).toHaveValue('CONV-1');

    resposta.resolve(responderSucesso(201));

    expect(await screen.findByText('AUT-9')).toBeVisible();
    expect(botaoRegistrar()).toBeEnabled();
    expect(pedidos).toHaveLength(1);
  });

  describe('foco durante o envio pelo botão', () => {
    /** O jsdom mantém o foco no botão que se desabilita; os navegadores o perdem. */
    const perderFocoComoNoNavegador = () => act(() => (document.activeElement as HTMLElement).blur());

    it.each([
      ['sucesso', () => responderSucesso(201), 'Registrar autorização'],
      ['falha', () => HttpResponse.error(), 'Tentar de novo'],
    ])('volta ao botão após %s', async (_caso, responder, texto) => {
      const resposta = Promise.withResolvers<Response>();
      simularApi(() => resposta.promise);
      await preencherEEnviar();
      expect(await screen.findByRole('button', { name: 'Registrando...' })).toBeDisabled();
      perderFocoComoNoNavegador();

      resposta.resolve(responder());

      await waitFor(() => expect(screen.getByRole('button', { name: texto })).toHaveFocus());
    });

    it('fica onde o usuário o colocou', async () => {
      const resposta = Promise.withResolvers<Response>();
      simularApi(() => resposta.promise);
      const usuario = await preencherEEnviar();
      await screen.findByRole('button', { name: 'Registrando...' });
      await usuario.click(campoBeneficiario());

      resposta.resolve(responderSucesso(201));

      expect(await screen.findByText('AUT-9')).toBeVisible();
      expect(campoBeneficiario()).toHaveFocus();
    });
  });
});
