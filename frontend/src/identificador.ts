/** Mesmo formato exigido pela API para beneficiário, convênio e parcela. */
const FORMATO = /^[A-Za-z0-9_-]{1,50}$/;

export function normalizarIdentificador(digitado: string): string {
  return digitado.trim();
}

/** Devolve a mensagem de erro ou `null` se o identificador é válido. */
export function validarIdentificador(identificador: string): string | null {
  if (identificador === '') {
    return 'Preencha este campo.';
  }
  return FORMATO.test(identificador)
    ? null
    : 'Use até 50 letras sem acento, números, hífen ou sublinhado.';
}
