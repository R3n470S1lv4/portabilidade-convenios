import { act } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { vi } from 'vitest';
import type { Evento, Operacao, OperacaoDoPainel } from '../api/operacoes';
import { servidor } from './servidor';

export const NO_PAINEL: OperacaoDoPainel = {
  id: 'OP-1',
  beneficiarioId: 'BEN-1',
  quantidadeParcelas: 2,
  valorTotal: 1250.3,
  status: 'PENDENTE',
  situacaoAcompanhamento: 'AUTOMATICO',
  criadaEm: '2026-03-01T15:30:00Z',
};

const EVENTO: Evento = {
  ocorridoEm: '2026-03-01T15:30:00Z',
  tipo: 'OPERACAO_SOLICITADA',
  tipoFalha: null,
  statusAnterior: null,
  statusNovo: null,
  detalhe: null,
};

export const criarEvento = (dados: Partial<Evento>): Evento => ({ ...EVENTO, ...dados });

export const PENDENTE: Operacao = {
  id: 'OP-1',
  beneficiarioId: 'BEN-1',
  status: 'PENDENTE',
  protocolo: null,
  motivoRejeicao: null,
  criadaEm: '2026-03-01T15:30:00Z',
  valorTotal: 1250.3,
  parcelas: [
    { parcelaId: 'P1', convenioId: 'CONV-1', valor: 1250.1, dataDesconto: '2026-12-31' },
    { parcelaId: 'P2', convenioId: 'CONV-2', valor: 0.2, dataDesconto: '2027-01-31' },
  ],
  contaRecebimento: { banco: '001', agencia: '1234-5', contaMascarada: '****89', situacao: 'SOLICITADA' },
  acompanhamento: { situacao: 'AUTOMATICO', ultimaTentativaEm: null },
  eventos: [EVENTO],
};

export const CONFIRMADA: Operacao = {
  ...PENDENTE,
  status: 'CONFIRMADA',
  protocolo: 'PROT-7',
  contaRecebimento: { ...PENDENTE.contaRecebimento, situacao: 'VIGENTE' },
  acompanhamento: { situacao: 'ENCERRADO', ultimaTentativaEm: '2026-03-01T15:31:00Z' },
};

export const REJEITADA: Operacao = {
  ...CONFIRMADA,
  status: 'REJEITADA',
  contaRecebimento: { ...PENDENTE.contaRecebimento, situacao: 'NAO_APLICADA' },
};

type Resposta = () => Response | Promise<Response>;

export const responderPainel = (...operacoes: OperacaoDoPainel[]): Resposta => () => HttpResponse.json({ operacoes });
export const responderOperacao = (operacao: Operacao): Resposta => () => HttpResponse.json(operacao);
export const naoResponder: Resposta = () => new Promise<never>(() => {});

/** Responde na ordem dada e repete a última. Devolve os caminhos consultados. */
function simularConsulta(caminho: string, respostas: readonly Resposta[]): string[] {
  const consultas: string[] = [];
  servidor.use(http.get(caminho, ({ request }) => {
    const responder = respostas[Math.min(consultas.length, respostas.length - 1)];
    consultas.push(new URL(request.url).pathname);
    return responder?.();
  }));
  return consultas;
}

export const simularPainel = (...respostas: Resposta[]) => simularConsulta('/api/operacoes', respostas);
export const simularOperacao = (...respostas: Resposta[]) => simularConsulta('/api/operacoes/:id', respostas);

/**
 * Simula só os intervalos: os demais relógios fazem funcionar a espera dos testes e o servidor simulado.
 * As chamadas são contadas no `fetch`, no instante em que partem.
 */
export function simularRelogio() {
  vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval'] });
  const chamadas = vi.spyOn(globalThis, 'fetch');
  return {
    contarChamadas: () => chamadas.mock.calls.length,
    avancar: (milissegundos: number) => act(() => vi.advanceTimersByTimeAsync(milissegundos)),
  };
}

export function restaurarRelogio() {
  vi.useRealTimers();
  vi.restoreAllMocks();
}
