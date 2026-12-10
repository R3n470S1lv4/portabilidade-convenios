import { http, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';
import { responderProblema, servidor } from '../testes/servidor';
import { buscar, enviar } from './cliente';
import { ErroDaApi, MENSAGEM_SERVIDOR_INACESSIVEL, ServidorInacessivel } from './erros';

const obterErro = () => enviar('/exemplo', {}).then(
  () => expect.fail('deveria ter falhado'),
  (erro: unknown) => erro,
);

const responder = (resposta: () => Response) => servidor.use(http.post('/api/exemplo', resposta));

describe('cliente HTTP', () => {
  it('envia JSON e devolve o status e o corpo', async () => {
    servidor.use(http.post('/api/exemplo', async ({ request }) => HttpResponse.json(
      { recebido: await request.json(), tipo: request.headers.get('Content-Type') },
      { status: 201 },
    )));

    expect(await enviar('/exemplo', { a: 1 })).toEqual({
      status: 201,
      corpo: { recebido: { a: 1 }, tipo: 'application/json' },
    });
  });

  it('envia também os cabeçalhos pedidos', async () => {
    servidor.use(http.post('/api/exemplo', ({ request }) => HttpResponse.json({
      chave: request.headers.get('Idempotency-Key'),
      tipo: request.headers.get('Content-Type'),
    })));

    expect((await enviar('/exemplo', {}, { 'Idempotency-Key': 'C1' })).corpo)
      .toEqual({ chave: 'C1', tipo: 'application/json' });
  });

  it('busca e devolve o corpo', async () => {
    servidor.use(http.get('/api/exemplo', () => HttpResponse.json({ a: 1 })));

    expect(await buscar('/exemplo')).toEqual({ a: 1 });
  });

  it('a busca falha com os mesmos erros tipados', async () => {
    servidor.use(http.get('/api/exemplo', () => responderProblema(403, { codigo: 'SEM_AUTORIZACAO', detail: 'Não.' })));

    await expect(buscar('/exemplo')).rejects.toMatchObject({ status: 403, codigo: 'SEM_AUTORIZACAO' });
  });

  it('converte problem+json em erro tipado', async () => {
    const campos = [{ campo: 'convenioId', mensagem: 'inválido' }];
    responder(() => responderProblema(400, { codigo: 'VALIDACAO', title: 'T', detail: 'Confira.', campos }));

    const erro = await obterErro();

    expect(erro).toBeInstanceOf(ErroDaApi);
    expect(erro).toMatchObject({ status: 400, codigo: 'VALIDACAO', message: 'Confira.', campos, parcelas: [] });
  });

  it('traz as parcelas recusadas', async () => {
    const parcelas = [{ parcelaId: 'P1', motivo: 'EM_OPERACAO' }];
    responder(() => responderProblema(422, { codigo: 'PARCELA_INELEGIVEL', detail: 'Não.', parcelas }));

    expect(await obterErro()).toMatchObject({ parcelas, campos: [] });
  });

  it('mantém o detalhe de um código que não conhece', async () => {
    responder(() => responderProblema(418, { codigo: 'NOVIDADE', detail: 'Algo novo.' }));

    expect(await obterErro()).toMatchObject({ codigo: 'DESCONHECIDO', message: 'Algo novo.' });
  });

  it.each([
    ['sem resposta', () => HttpResponse.error()],
    ['HTML no 400', () => HttpResponse.html('<h1>Bad Request</h1>', { status: 400 })],
    ['texto do proxy com o backend desligado', () => HttpResponse.text('', { status: 502 })],
    ['HTML no 200', () => HttpResponse.html('<p>oi</p>')],
    ['JSON quebrado', () => new HttpResponse('{', { headers: { 'Content-Type': 'application/json' } })],
    ['JSON de erro fora do formato', () => HttpResponse.json({ erro: 'x' }, { status: 500 })],
    ['JSON de erro nulo', () => HttpResponse.json(null, { status: 500 })],
  ])('trata como servidor inacessível: %s', async (_caso, resposta) => {
    responder(resposta);

    const erro = await obterErro();

    expect(erro).toBeInstanceOf(ServidorInacessivel);
    expect(erro).toHaveProperty('message', MENSAGEM_SERVIDOR_INACESSIVEL);
  });

  it('guarda a causa do servidor inacessível, para diagnóstico', async () => {
    responder(() => new HttpResponse('{', { headers: { 'Content-Type': 'application/json' } }));

    expect(await obterErro()).toHaveProperty('cause', expect.any(SyntaxError));
  });
});
