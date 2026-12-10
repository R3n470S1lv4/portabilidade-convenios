import { screen } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import type { Parcela } from '../api/agenda';
import { servidor } from './servidor';

const ABERTA: Parcela = {
  parcelaId: 'P1',
  convenioId: 'CONV-1',
  valor: 1250.1,
  dataDesconto: '2026-12-31',
  status: 'ABERTA',
  elegivel: true,
  motivoInelegibilidade: null,
};

export const P1 = ABERTA;
export const P2: Parcela = { ...ABERTA, parcelaId: 'P2', convenioId: 'CONV-2', valor: 0.2 };
export const P3_LIQUIDADA: Parcela = {
  ...ABERTA, parcelaId: 'P3', status: 'LIQUIDADA', elegivel: false, motivoInelegibilidade: 'STATUS_NAO_ABERTA',
};
export const P4_RESERVADA: Parcela = {
  ...ABERTA, parcelaId: 'P4', elegivel: false, motivoInelegibilidade: 'EM_OPERACAO',
};

type Resposta = () => Response | Promise<Response>;

export const responderAgenda = (...parcelas: Parcela[]) =>
  () => HttpResponse.json({ beneficiarioId: 'BEN-1', parcelas });

/** Responde às consultas na ordem dada e repete a última. Devolve os beneficiários consultados. */
export function simularAgenda(...respostas: Resposta[]): string[] {
  const consultados: string[] = [];
  servidor.use(http.get('/api/beneficiarios/:id/agenda', ({ params }) => {
    const responder = respostas[Math.min(consultados.length, respostas.length - 1)];
    consultados.push(String(params.id));
    return responder?.();
  }));
  return consultados;
}

export type Envio = { readonly chave: string | null; readonly corpo: unknown };

/** O mesmo, para a criação de operações. */
export function simularCriacao(...respostas: Resposta[]): Envio[] {
  const envios: Envio[] = [];
  servidor.use(http.post('/api/operacoes', async ({ request }) => {
    const responder = respostas[Math.min(envios.length, respostas.length - 1)];
    envios.push({ chave: request.headers.get('Idempotency-Key'), corpo: await request.json() });
    return responder?.();
  }));
  return envios;
}

export const responderCriada = (status = 201) => () => HttpResponse.json({ id: 'OP-1' }, { status });

export const campoBeneficiario = () => screen.getByLabelText('Beneficiário');
export const caixaDaParcela = (id: string) => screen.getByRole('checkbox', { name: `Selecionar parcela ${id}` });
export const esperarParcela = (id: string) => screen.findByRole('checkbox', { name: `Selecionar parcela ${id}` });
