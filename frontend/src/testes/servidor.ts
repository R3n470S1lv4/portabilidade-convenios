import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';

/**
 * Backend simulado. Cada teste define as respostas de que precisa. Só o detalhe da operação já vem simulado,
 * sem responder: criar uma operação o abre, e o teste pode terminar antes de a consulta chegar aqui.
 */
export const servidor = setupServer(http.get('/api/operacoes/:id', () => new Promise<never>(() => {})));

export function responderProblema(status: number, problema: Record<string, unknown>) {
  return HttpResponse.json(
    { status, ...problema },
    { status, headers: { 'Content-Type': 'application/problem+json' } },
  );
}
