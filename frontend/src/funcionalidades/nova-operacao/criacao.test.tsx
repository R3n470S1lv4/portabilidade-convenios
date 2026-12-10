import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { HttpResponse } from 'msw';
import { afterEach, describe, expect, it, vi } from 'vitest';
import type { Parcela } from '../../api/agenda';
import { MENSAGEM_SERVIDOR_INACESSIVEL } from '../../api/erros';
import {
  caixaDaParcela, campoBeneficiario, esperarParcela, P1, P2, responderAgenda, responderCriada, simularAgenda, simularCriacao,
} from '../../testes/novaOperacao';
import { renderizarAplicacao } from '../../testes/renderizarAplicacao';
import { responderProblema } from '../../testes/servidor';

const UUID = /^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/;
const CONTA = { banco: '001', agencia: '1234-5', conta: '98.765-X' };
const campo = (rotulo: string) => screen.getByLabelText(rotulo);
const botaoConfirmar = () => screen.getByRole('button', { name: 'Confirmar operação' });

async function abrirAgenda() {
  const roteador = renderizarAplicacao('/operacoes/nova?beneficiario=BEN-1');
  await esperarParcela('P1');
  await waitFor(() => expect(botaoConfirmar()).toBeEnabled());
  return { roteador, usuario: userEvent.setup() };
}

async function preencher() {
  const tela = await abrirAgenda();
  await tela.usuario.click(caixaDaParcela('P2'));
  await tela.usuario.click(caixaDaParcela('P1'));
  await tela.usuario.type(campo('Banco'), ` ${CONTA.banco} `);
  await tela.usuario.type(campo('Agência'), CONTA.agencia);
  await tela.usuario.type(campo('Conta'), CONTA.conta);
  return tela;
}

async function preencherEConfirmar() {
  const tela = await preencher();
  await tela.usuario.click(botaoConfirmar());
  return tela;
}

describe('criação da operação', () => {
  afterEach(() => vi.restoreAllMocks());

  it('CA-03.1: mostra quantidade e total, cria e abre a operação', async () => {
    simularAgenda(responderAgenda(P1, P2));
    const envios = simularCriacao(responderCriada());
    const { usuario, roteador } = await preencher();
    expect(screen.getByText('2 parcelas selecionadas. Total: R$ 1.250,30')).toBeVisible();

    await usuario.click(botaoConfirmar());

    expect(await screen.findByRole('heading', { level: 1, name: 'Detalhe da operação' })).toBeVisible();
    expect(roteador.state.location.pathname).toBe('/operacoes/OP-1');
    expect(envios).toEqual([{
      chave: expect.stringMatching(UUID),
      corpo: { beneficiarioId: 'BEN-1', parcelaIds: ['P1', 'P2'], contaRecebimento: CONTA },
    }]);
  });

  it('CA-03.4: a resposta 200, de pedido repetido, também abre a operação', async () => {
    simularAgenda(responderAgenda(P1, P2));
    simularCriacao(responderCriada(200));

    const { roteador } = await preencherEConfirmar();

    await waitFor(() => expect(roteador.state.location.pathname).toBe('/operacoes/OP-1'));
  });

  it('a quantidade e o total acompanham a seleção', async () => {
    simularAgenda(responderAgenda(P1, P2));
    const { usuario } = await abrirAgenda();
    expect(screen.getByText(/^Nenhuma parcela selecionada/)).toBeVisible();

    await usuario.click(caixaDaParcela('P2'));
    expect(screen.getByText('1 parcela selecionada. Total: R$ 0,20')).toBeVisible();

    await usuario.click(caixaDaParcela('P2'));
    expect(screen.getByText(/^Nenhuma parcela selecionada/)).toBeVisible();
  });

  it('CA-03.2: seleção vazia e campos em branco são apontados sem chamar a API', async () => {
    simularAgenda(responderAgenda(P1, P2));
    const envios = simularCriacao(responderCriada());
    const { usuario } = await abrirAgenda();
    await usuario.type(campo('Agência'), '   ');

    await usuario.click(botaoConfirmar());

    expect(screen.getByRole('group', { name: 'Parcelas' })).toHaveAccessibleDescription('Selecione ao menos uma parcela.');
    expect(caixaDaParcela('P1')).toHaveFocus();
    for (const rotulo of ['Banco', 'Agência', 'Conta']) {
      expect(campo(rotulo)).toHaveAccessibleDescription('Preencha este campo.');
    }
    expect(envios).toEqual([]);

    await usuario.click(caixaDaParcela('P1'));
    await usuario.type(campo('Banco'), '1');

    expect(screen.queryByText('Selecione ao menos uma parcela.')).not.toBeInTheDocument();
    expect(campo('Banco')).toBeValid();
    expect(campo('Conta')).toBeInvalid();
  });

  it('CA-03.2: dado bancário fora do formato é apontado sem chamar a API', async () => {
    simularAgenda(responderAgenda(P1, P2));
    const envios = simularCriacao(responderCriada());
    const { usuario } = await preencher();
    await usuario.type(campo('Conta'), 'abc');

    await usuario.click(botaoConfirmar());

    expect(campo('Conta')).toHaveAccessibleDescription('Use até 20 caracteres: números, X, ponto ou hífen.');
    expect(campo('Conta')).toHaveFocus();
    expect(envios).toEqual([]);
  });

  it('o erro 400 do backend aparece no campo', async () => {
    const campos = [{ campo: 'contaRecebimento.agencia', mensagem: 'não é aceita' }];
    simularAgenda(responderAgenda(P1, P2));
    simularCriacao(() => responderProblema(400, { codigo: 'VALIDACAO', detail: 'Confira os dados.', campos }));

    await preencherEConfirmar();

    await waitFor(() => expect(campo('Agência')).toHaveAccessibleDescription('não é aceita'));
    expect(campo('Agência')).toHaveFocus();
    expect(screen.queryByText('Confira os dados.')).not.toBeInTheDocument();
  });

  it('o erro 400 sem campo conhecido aparece como mensagem geral', async () => {
    simularAgenda(responderAgenda(P1, P2));
    simularCriacao(() => responderProblema(400, { codigo: 'VALIDACAO', detail: 'Confira os dados.', campos: [] }));

    await preencherEConfirmar();

    expect(await screen.findByRole('alert')).toHaveTextContent('Confira os dados.');
    expect(botaoConfirmar()).toBeEnabled();
  });

  it('CA-03.3: 422 identifica a parcela e o motivo, e permite atualizar a agenda', async () => {
    const consultados = simularAgenda(
      responderAgenda(P1, P2),
      responderAgenda(P1, { ...P2, elegivel: false, motivoInelegibilidade: 'EM_OPERACAO' }),
    );
    const parcelas = [{ parcelaId: 'P2', motivo: 'EM_OPERACAO' }, { parcelaId: 'P9', motivo: 'NAO_ENCONTRADA' }];
    simularCriacao(() => responderProblema(422, { codigo: 'PARCELA_INELEGIVEL', detail: 'Recusada.', parcelas }));
    const { usuario } = await preencherEConfirmar();

    const alerta = await screen.findByRole('alert');
    expect(alerta).toHaveTextContent('Recusada.');
    expect(within(alerta).getAllByRole('listitem').map((item) => item.textContent)).toEqual([
      'Parcela P2: Já está em uma operação',
      'Parcela P9: Não foi encontrada na agenda',
    ]);

    await usuario.click(within(alerta).getByRole('button', { name: 'Atualizar agenda' }));

    await waitFor(() => expect(caixaDaParcela('P2')).toBeDisabled());
    expect(caixaDaParcela('P2')).not.toBeChecked();
    expect(caixaDaParcela('P1')).toBeChecked();
    expect(campo('Conta')).toHaveValue(CONTA.conta);
    await waitFor(() => expect(screen.queryByRole('alert')).not.toBeInTheDocument());
    expect(screen.getByRole('heading', { name: 'Agenda de BEN-1' })).toHaveFocus();
    expect(consultados).toHaveLength(2);
  });

  it('a falha ao atualizar a agenda não perde o que foi preenchido', async () => {
    simularAgenda(responderAgenda(P1, P2), () => HttpResponse.error(), responderAgenda(P1, P2));
    const parcelas = [{ parcelaId: 'P2', motivo: 'EM_OPERACAO' }];
    simularCriacao(() => responderProblema(422, { codigo: 'PARCELA_INELEGIVEL', detail: 'Recusada.', parcelas }));
    const { usuario } = await preencherEConfirmar();
    await usuario.click(await screen.findByRole('button', { name: 'Atualizar agenda' }));
    expect(await screen.findByText(MENSAGEM_SERVIDOR_INACESSIVEL)).toBeVisible();

    await usuario.click(await screen.findByRole('button', { name: 'Tentar de novo' }));

    expect(await esperarParcela('P1')).toBeChecked();
    expect(campo('Conta')).toHaveValue(CONTA.conta);
  });

  it('403 na criação leva ao registro da autorização', async () => {
    simularAgenda(responderAgenda(P1, P2));
    simularCriacao(() => responderProblema(403, { codigo: 'SEM_AUTORIZACAO', detail: 'Não autorizou.' }));

    await preencherEConfirmar();

    expect(await screen.findByRole('alert')).toHaveTextContent('Não autorizou.');
    expect(screen.getByRole('link', { name: 'Registrar autorização' })).toHaveAttribute('href', '/autorizacoes');
  });

  it('CA-03.4: clique duplo envia uma só vez, e bloqueia a tela durante o envio', async () => {
    const resposta = Promise.withResolvers<Response>();
    simularAgenda(responderAgenda(P1, P2));
    const envios = simularCriacao(() => resposta.promise);
    const { roteador } = await preencher();

    // Sem pausa entre os cliques: o segundo chega antes de o botão se desabilitar.
    const botao = botaoConfirmar();
    fireEvent.click(botao);
    fireEvent.click(botao);

    expect(await screen.findByRole('button', { name: 'Enviando...' })).toBeDisabled();
    expect(caixaDaParcela('P1')).toBeDisabled();
    expect(campo('Conta')).toHaveAttribute('readonly');
    expect(campoBeneficiario()).toHaveAttribute('readonly');
    expect(screen.getByRole('button', { name: 'Consultar agenda' })).toBeDisabled();

    resposta.resolve(responderCriada()());
    await waitFor(() => expect(roteador.state.location.pathname).toBe('/operacoes/OP-1'));
    expect(envios).toHaveLength(1);
  });

  it('editar no instante do envio não descarta a resposta', async () => {
    simularAgenda(responderAgenda(P1, P2));
    simularCriacao(responderCriada());
    const { roteador } = await preencher();

    // Sem pausa: a edição chega antes de a tela ser bloqueada.
    fireEvent.click(botaoConfirmar());
    fireEvent.change(campo('Conta'), { target: { value: '1' } });

    await waitFor(() => expect(roteador.state.location.pathname).toBe('/operacoes/OP-1'));
  });

  it('sair da tela durante o envio não traz o operador de volta', async () => {
    const resposta = Promise.withResolvers<Response>();
    simularAgenda(responderAgenda(P1, P2));
    simularCriacao(() => resposta.promise);
    const { usuario, roteador } = await preencherEConfirmar();
    await screen.findByRole('button', { name: 'Enviando...' });
    await usuario.click(screen.getByRole('link', { name: 'Autorizações' }));
    await usuario.click(screen.getByRole('link', { name: 'Nova operação' }));
    const consultar = screen.getByRole('button', { name: 'Consultar agenda' });
    expect(consultar).toBeDisabled();

    resposta.resolve(responderCriada()());
    // A consulta só é liberada quando o envio termina.
    await waitFor(() => expect(consultar).toBeEnabled());

    expect(roteador.state.location.pathname).toBe('/operacoes/nova');
  });

  it.each([
    ['503', () => responderProblema(503, { codigo: 'CENTRAL_INDISPONIVEL', detail: 'Indisponível.' }), 'Indisponível.'],
    ['servidor desligado', () => HttpResponse.error(), MENSAGEM_SERVIDOR_INACESSIVEL],
  ])('CA-03.4: o reenvio após %s usa a mesma chave', async (_caso, falha, mensagem) => {
    simularAgenda(responderAgenda(P1, P2));
    const envios = simularCriacao(falha, responderCriada());
    const { usuario, roteador } = await preencherEConfirmar();
    expect(await screen.findByRole('alert')).toHaveTextContent(mensagem);

    await usuario.click(screen.getByRole('button', { name: 'Tentar de novo' }));

    await waitFor(() => expect(roteador.state.location.pathname).toBe('/operacoes/OP-1'));
    expect(envios).toHaveLength(2);
    expect(envios[1]).toEqual(envios[0]);
  });

  it('CA-03.4: desfazer a mudança antes de reenviar mantém a chave', async () => {
    simularAgenda(responderAgenda(P1, P2));
    const envios = simularCriacao(() => HttpResponse.error());
    const { usuario } = await preencherEConfirmar();
    await screen.findByRole('button', { name: 'Tentar de novo' });
    await usuario.click(caixaDaParcela('P1'));
    await usuario.click(caixaDaParcela('P1'));

    await usuario.click(botaoConfirmar());

    await waitFor(() => expect(envios).toHaveLength(2));
    expect(envios[1]).toEqual(envios[0]);
  });

  type Usuario = ReturnType<typeof userEvent.setup>;

  it.each([
    ['as parcelas', (usuario: Usuario) => usuario.click(caixaDaParcela('P1'))],
    ['o banco', (usuario: Usuario) => usuario.type(campo('Banco'), '{Backspace}9')],
    ['a agência', (usuario: Usuario) => usuario.type(campo('Agência'), '9')],
    ['a conta', (usuario: Usuario) => usuario.type(campo('Conta'), '9')],
  ])('CA-03.4: mudar %s apaga o erro e gera outra chave', async (_caso, mudar) => {
    simularAgenda(responderAgenda(P1, P2));
    const envios = simularCriacao(() => HttpResponse.error());
    const { usuario } = await preencherEConfirmar();
    await screen.findByRole('button', { name: 'Tentar de novo' });

    await mudar(usuario);
    // O erro era do pedido anterior.
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
    await usuario.click(botaoConfirmar());

    await waitFor(() => expect(envios).toHaveLength(2));
    expect(envios[1]?.chave).toMatch(UUID);
    expect(envios[1]?.chave).not.toBe(envios[0]?.chave);
  });

  it('consultar a agenda de novo apaga o erro da criação e mantém a chave, mesmo se a ordem mudar', async () => {
    simularAgenda(responderAgenda(P1, P2), responderAgenda(P2, P1));
    const envios = simularCriacao(() => HttpResponse.error(), responderCriada());
    const { usuario } = await preencherEConfirmar();
    await screen.findByRole('alert');

    await usuario.click(screen.getByRole('button', { name: 'Consultar agenda' }));
    await waitFor(() => expect(screen.getAllByRole('checkbox')[0]).toBe(caixaDaParcela('P2')));
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
    await waitFor(() => expect(botaoConfirmar()).toBeEnabled());
    await usuario.click(botaoConfirmar());

    await waitFor(() => expect(envios).toHaveLength(2));
    expect(envios[1]).toEqual(envios[0]);
  });

  it('a parcela que deixou de ser elegível não volta marcada', async () => {
    const p2Reservada: Parcela = { ...P2, elegivel: false, motivoInelegibilidade: 'EM_OPERACAO' };
    simularAgenda(responderAgenda(P1, P2), responderAgenda(P1, p2Reservada), responderAgenda(P1, P2));
    const { usuario } = await preencher();
    const consultar = screen.getByRole('button', { name: 'Consultar agenda' });
    await usuario.click(consultar);
    await waitFor(() => expect(caixaDaParcela('P2')).toBeDisabled());
    await waitFor(() => expect(consultar).toBeEnabled());

    await usuario.click(consultar);

    await waitFor(() => expect(caixaDaParcela('P2')).toBeEnabled());
    expect(caixaDaParcela('P2')).not.toBeChecked();
    expect(screen.getByText('1 parcela selecionada. Total: R$ 1.250,10')).toBeVisible();
  });

  it('409 de chave: avisa, e a próxima confirmação usa chave nova', async () => {
    simularAgenda(responderAgenda(P1, P2));
    const envios = simularCriacao(
      () => responderProblema(409, { codigo: 'CHAVE_IDEMPOTENCIA_CONFLITO', detail: 'Conflito.' }),
      responderCriada(),
    );
    const { usuario, roteador } = await preencherEConfirmar();
    expect(await screen.findByRole('alert')).toHaveTextContent('Confirme de novo');

    await usuario.click(botaoConfirmar());

    await waitFor(() => expect(roteador.state.location.pathname).toBe('/operacoes/OP-1'));
    expect(envios[1]?.corpo).toEqual(envios[0]?.corpo);
    expect(envios[1]?.chave).not.toBe(envios[0]?.chave);
  });

  it('a conta não vai para endereço, armazenamento nem console', async () => {
    const metodos = ['log', 'info', 'warn', 'error', 'debug'] as const;
    const console_ = metodos.map((metodo) => vi.spyOn(console, metodo));
    simularAgenda(responderAgenda(P1, P2));
    simularCriacao(() => HttpResponse.error(), responderCriada());
    const { usuario, roteador } = await preencherEConfirmar();
    await usuario.click(await screen.findByRole('button', { name: 'Tentar de novo' }));
    await waitFor(() => expect(roteador.state.location.pathname).toBe('/operacoes/OP-1'));

    const rastros = JSON.stringify([
      roteador.state.location, { ...localStorage }, { ...sessionStorage }, document.cookie,
      console_.map((espiao) => espiao.mock.calls),
    ]);
    expect(rastros).not.toContain(CONTA.conta);
  });
});
