import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';
import { MENSAGEM_SERVIDOR_INACESSIVEL } from '../../api/erros';
import {
  caixaDaParcela, campoBeneficiario, esperarParcela, P1, P2, P3_LIQUIDADA, P4_RESERVADA, responderAgenda, simularAgenda,
} from '../../testes/novaOperacao';
import { renderizarAplicacao } from '../../testes/renderizarAplicacao';
import { responderProblema } from '../../testes/servidor';

const ENDERECO = '/operacoes/nova';
const NENHUM_DESCONTO = 'Nenhum desconto futuro encontrado';
const botaoConsultar = () => screen.getByRole('button', { name: 'Consultar agenda' });

async function consultar(beneficiario = 'BEN-1') {
  const roteador = renderizarAplicacao(ENDERECO);
  const usuario = userEvent.setup();
  if (beneficiario) await usuario.type(campoBeneficiario(), beneficiario);
  await usuario.click(botaoConsultar());
  return { usuario, roteador };
}

const obterTextosDaLinha = (parcelaId: string) => {
  const linha = screen.getByRole('row', { name: new RegExp(parcelaId) });
  return within(linha).getAllByRole('cell').map((celula) => celula.textContent);
};

describe('consulta da agenda', () => {
  it('CA-02.1: mostra as parcelas, com a seleção só das elegíveis', async () => {
    const consultados = simularAgenda(responderAgenda(P1, P3_LIQUIDADA, P4_RESERVADA));

    await consultar('  BEN-1 ');

    expect(await esperarParcela('P1')).toBeEnabled();
    expect(screen.getByRole('heading', { name: 'Agenda de BEN-1' })).toBeVisible();
    expect(obterTextosDaLinha('P1')).toEqual(
      ['', 'P1', 'CONV-1', '31/12/2026', 'R$\u00a01.250,10', 'Aberta', 'Elegível'],
    );
    expect(caixaDaParcela('P3')).toBeDisabled();
    expect(obterTextosDaLinha('P3').slice(-2)).toEqual(['Liquidada', 'Inelegível: Não está aberta']);
    expect(caixaDaParcela('P4')).toBeDisabled();
    expect(obterTextosDaLinha('P4').at(-1)).toBe('Inelegível: Já está em uma operação');
    expect(consultados).toEqual(['BEN-1']);
  });

  it('consulta o beneficiário do endereço, sem mover o foco', async () => {
    const consultados = simularAgenda(responderAgenda(P1));

    renderizarAplicacao(`${ENDERECO}?beneficiario=BEN-1`);

    expect(await esperarParcela('P1')).toBeVisible();
    expect(campoBeneficiario()).toHaveValue('BEN-1');
    expect(consultados).toEqual(['BEN-1']);
    await waitFor(() => expect(botaoConsultar()).toBeEnabled());
    expect(document.body).toHaveFocus();
  });

  it('sem beneficiário no endereço, não consulta nem aponta erro', () => {
    const consultados = simularAgenda(responderAgenda(P1));

    renderizarAplicacao(`${ENDERECO}?beneficiario=`);

    expect(campoBeneficiario()).toBeValid();
    expect(consultados).toEqual([]);
  });

  it('beneficiário inválido no endereço é apontado sem chamar a API', () => {
    const consultados = simularAgenda(responderAgenda(P1));

    renderizarAplicacao(`${ENDERECO}?beneficiario=a%2Fb`);

    expect(campoBeneficiario()).toHaveValue('a/b');
    expect(campoBeneficiario()).toBeInvalid();
    expect(consultados).toEqual([]);
  });

  it.each([
    ['vazio', ''],
    ['só espaços', '  '],
    ['com barra', 'a/b'],
  ])('beneficiário %s é apontado sem chamar a API', async (_caso, digitado) => {
    const consultados = simularAgenda(responderAgenda(P1));

    const { usuario } = await consultar(digitado);

    expect(campoBeneficiario()).toHaveAccessibleDescription(/Preencha|Use até 50/);
    expect(campoBeneficiario()).toHaveFocus();
    expect(consultados).toEqual([]);

    await usuario.type(campoBeneficiario(), 'x');
    expect(campoBeneficiario()).toBeValid();
  });

  it('cada consulta inválida anuncia o erro de novo, mesmo o do endereço', async () => {
    renderizarAplicacao(`${ENDERECO}?beneficiario=a%2Fb`);
    const primeiro = screen.getByRole('alert');

    await userEvent.click(botaoConsultar());

    expect(screen.getByRole('alert')).toHaveTextContent(/Use até 50/);
    expect(screen.getByRole('alert')).not.toBe(primeiro);
    expect(campoBeneficiario()).toHaveFocus();
  });

  it('CA-02.2: sem autorização, orienta e leva ao registro', async () => {
    simularAgenda(() => responderProblema(403, { codigo: 'SEM_AUTORIZACAO', detail: 'Ainda não autorizou.' }));

    const { usuario } = await consultar();

    expect(await screen.findByRole('alert')).toHaveTextContent('Ainda não autorizou.');
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
    expect(screen.queryByText(NENHUM_DESCONTO)).not.toBeInTheDocument();
    expect(botaoConsultar()).toBeEnabled();
    await usuario.click(screen.getByRole('link', { name: 'Registrar autorização' }));
    expect(screen.getByRole('heading', { level: 1, name: 'Registrar autorização' })).toBeVisible();
  });

  it('CA-02.4: agenda vazia tem mensagem própria', async () => {
    simularAgenda(responderAgenda());

    await consultar();

    expect(await screen.findByText(NENHUM_DESCONTO)).toBeVisible();
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
    expect(screen.queryByLabelText('Banco')).not.toBeInTheDocument();
  });

  it('só com parcelas inelegíveis, não pede a conta', async () => {
    simularAgenda(responderAgenda(P3_LIQUIDADA));

    await consultar();

    expect(await screen.findByText('Nenhuma parcela pode ser portada.')).toBeVisible();
    expect(screen.queryByLabelText('Banco')).not.toBeInTheDocument();
  });

  it.each([
    ['502', () => responderProblema(502, { codigo: 'CENTRAL_RESPOSTA_INESPERADA', detail: 'Inesperada.' }), 'Inesperada.'],
    ['503', () => responderProblema(503, { codigo: 'CENTRAL_INDISPONIVEL', detail: 'Indisponível.' }), 'Indisponível.'],
    ['504', () => responderProblema(504, { codigo: 'CENTRAL_TIMEOUT', detail: 'Demorou.' }), 'Demorou.'],
    ['servidor desligado', () => HttpResponse.error(), MENSAGEM_SERVIDOR_INACESSIVEL],
  ])('CA-02.5: %s mostra o erro, nunca a agenda vazia, e permite tentar de novo', async (_caso, falha, mensagem) => {
    const consultados = simularAgenda(falha, responderAgenda(P1));
    const { usuario } = await consultar();

    expect(await screen.findByRole('alert')).toHaveTextContent(mensagem);
    expect(screen.queryByText(NENHUM_DESCONTO)).not.toBeInTheDocument();

    await usuario.click(await screen.findByRole('button', { name: 'Tentar de novo' }));

    expect(await esperarParcela('P1')).toBeVisible();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
    expect(consultados).toEqual(['BEN-1', 'BEN-1']);
  });

  it('CA-02.5: a falha ao consultar de novo substitui a agenda já mostrada', async () => {
    simularAgenda(responderAgenda(P1), () => HttpResponse.error());
    const { usuario } = await consultar();
    await esperarParcela('P1');

    await usuario.click(await screen.findByRole('button', { name: 'Consultar agenda' }));

    expect(await screen.findByRole('alert')).toHaveTextContent(MENSAGEM_SERVIDOR_INACESSIVEL);
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
  });

  it('avisa que está consultando', async () => {
    const resposta = Promise.withResolvers<Response>();
    simularAgenda(() => resposta.promise);

    await consultar();

    expect(await screen.findByRole('button', { name: 'Consultando...' })).toBeDisabled();
    expect(screen.getByRole('status')).toHaveTextContent('Consultando a agenda...');

    resposta.resolve(responderAgenda(P1)());
    expect(await esperarParcela('P1')).toBeVisible();
  });

  it('trocar o beneficiário limpa a seleção e a conta', async () => {
    const consultados = simularAgenda(responderAgenda(P1, P2));
    const { usuario } = await consultar();
    await usuario.click(await esperarParcela('P1'));
    await usuario.type(screen.getByLabelText('Conta'), '123');

    await usuario.clear(campoBeneficiario());
    await usuario.type(campoBeneficiario(), 'BEN-2{Enter}');

    expect(await screen.findByRole('heading', { name: 'Agenda de BEN-2' })).toBeVisible();
    expect(await esperarParcela('P1')).not.toBeChecked();
    expect(screen.getByLabelText('Conta')).toHaveValue('');
    expect(consultados).toEqual(['BEN-1', 'BEN-2']);
  });

  it('voltar no navegador mostra o beneficiário anterior, com a agenda consultada de novo', async () => {
    const consultados = simularAgenda(responderAgenda(P1), responderAgenda(P2), responderAgenda(P1));
    const { usuario, roteador } = await consultar();
    await esperarParcela('P1');
    await usuario.clear(campoBeneficiario());
    await usuario.type(campoBeneficiario(), 'BEN-2{Enter}');
    await esperarParcela('P2');

    await roteador.navigate(-1);

    expect(await esperarParcela('P1')).toBeVisible();
    expect(campoBeneficiario()).toHaveValue('BEN-1');
    expect(consultados).toEqual(['BEN-1', 'BEN-2', 'BEN-1']);
  });
});
