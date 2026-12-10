import { describe, expect, it } from 'vitest';
import { normalizarIdentificador, validarIdentificador } from './identificador';

describe('identificador', () => {
  it('remove os espaços das pontas', () => {
    expect(normalizarIdentificador('  BEN-001 ')).toBe('BEN-001');
  });

  it.each(['a', 'BEN_001-x', 'a'.repeat(50)])('aceita %s', (valor) => {
    expect(validarIdentificador(valor)).toBeNull();
  });

  it('pede o preenchimento quando vazio', () => {
    expect(validarIdentificador('')).toBe('Preencha este campo.');
  });

  it.each(['a/b', 'a b', 'ação', 'a\n', 'a'.repeat(51)])('recusa %j', (valor) => {
    expect(validarIdentificador(valor)).toBe('Use até 50 letras sem acento, números, hífen ou sublinhado.');
  });
});
