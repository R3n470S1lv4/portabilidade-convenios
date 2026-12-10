import { describe, expect, it } from 'vitest';
import { formatarData, formatarDataHora, formatarMoeda } from './formatacao';

describe('formatação', () => {
  it('mostra a moeda em reais', () => {
    expect(formatarMoeda(1234.5)).toBe('R$ 1.234,50');
  });

  it('mostra a data simples sem passar por fuso', () => {
    expect(formatarData('2026-03-01')).toBe('01/03/2026');
  });

  it('mostra data e hora no horário de São Paulo, qualquer que seja o fuso da máquina', () => {
    expect(new Date('2026-03-01T01:30:00Z').getHours()).toBe(17);
    expect(formatarDataHora('2026-03-01T01:30:00Z')).toBe('28/02/2026, 22:30');
  });
});
