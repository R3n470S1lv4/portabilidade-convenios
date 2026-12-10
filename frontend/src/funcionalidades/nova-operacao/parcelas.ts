const MOTIVOS: ReadonlyMap<string, string> = new Map([
  ['STATUS_NAO_ABERTA', 'Não está aberta'],
  ['DATA_NAO_FUTURA', 'O desconto já ocorreu ou é hoje'],
  ['EM_OPERACAO', 'Já está em uma operação'],
  ['NAO_ENCONTRADA', 'Não foi encontrada na agenda'],
]);

const MOTIVO_DESCONHECIDO = 'Não pode ser portada';

const STATUS: ReadonlyMap<string, string> = new Map([
  ['ABERTA', 'Aberta'],
  ['LIQUIDADA', 'Liquidada'],
]);

export function descreverMotivo(motivo: string | null): string {
  if (motivo === null) {
    return MOTIVO_DESCONHECIDO;
  }
  return MOTIVOS.get(motivo) ?? MOTIVO_DESCONHECIDO;
}

/** O status pertence à Central, que pode criar outros: o desconhecido é mostrado como veio. */
export function descreverStatus(status: string): string {
  return STATUS.get(status) ?? status;
}

/** Soma em centavos: em reais, 0,1 + 0,2 não dá 0,3. */
export function somarValores(valores: readonly number[]): number {
  return valores.reduce((centavos, valor) => centavos + Math.round(valor * 100), 0) / 100;
}
