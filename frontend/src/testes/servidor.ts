import { HttpResponse } from 'msw';
import { setupServer } from 'msw/node';

/** Backend simulado. Cada teste define as respostas de que precisa. */
export const servidor = setupServer();

export function responderProblema(status: number, problema: Record<string, unknown>) {
  return HttpResponse.json(
    { status, ...problema },
    { status, headers: { 'Content-Type': 'application/problem+json' } },
  );
}
