import { describe, expect, it } from 'vitest';
import { descreverMotivo, descreverStatus, somarValores } from './parcelas';

describe('parcelas', () => {
  it.each([
    [[], 0],
    [[0.1, 0.2], 0.3],
    [[150.5, 99.99, 0.01], 250.5],
    [[1.1, 2.2, 3.3], 6.6],
  ])('soma %j sem erro de arredondamento', (valores, total) => {
    expect(somarValores(valores)).toBe(total);
  });

  it.each([
    ['STATUS_NAO_ABERTA', 'Não está aberta'],
    ['DATA_NAO_FUTURA', 'O desconto já ocorreu ou é hoje'],
    ['EM_OPERACAO', 'Já está em uma operação'],
    ['NAO_ENCONTRADA', 'Não foi encontrada na agenda'],
    ['NOVIDADE', 'Não pode ser portada'],
    [null, 'Não pode ser portada'],
  ])('descreve o motivo %s', (motivo, texto) => {
    expect(descreverMotivo(motivo)).toBe(texto);
  });

  it.each([
    ['ABERTA', 'Aberta'],
    ['LIQUIDADA', 'Liquidada'],
    ['OUTRO', 'OUTRO'],
  ])('descreve o status %s', (status, texto) => {
    expect(descreverStatus(status)).toBe(texto);
  });
});
