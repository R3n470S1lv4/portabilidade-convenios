import { describe, expect, it } from 'vitest';
import { formatarData, formatarDataHora, formatarDataHoraComSegundos, formatarMoeda } from './formatacao';

describe('formatação', () => {
  it('mostra a moeda em reais', () => {
    expect(formatarMoeda(1234.5)).toBe('R$\u00a01.234,50');
  });

  it('mostra a data simples sem passar por fuso', () => {
    expect(formatarData('2026-03-01')).toBe('01/03/2026');
  });

  // Sem isto, o teste seguinte passaria em uma máquina em São Paulo mesmo se o fuso fosse esquecido.
  it('é testada em um fuso que não é o da tela (TZ no vite.config.ts)', () => {
    expect(Intl.DateTimeFormat().resolvedOptions().timeZone).toBe('America/Los_Angeles');
  });

  it('mostra data e hora no horário de São Paulo, qualquer que seja o fuso da máquina', () => {
    expect(formatarDataHora('2026-03-01T01:30:00Z')).toBe('28/02/2026, 22:30');
    expect(formatarDataHoraComSegundos('2026-03-01T01:30:05Z')).toBe('28/02/2026, 22:30:05');
  });
});
