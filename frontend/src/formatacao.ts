const MOEDA = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });

const DATA_HORA = criarFormatoDeDataHora('short');
const DATA_HORA_COM_SEGUNDOS = criarFormatoDeDataHora('medium');

export function formatarMoeda(valor: number): string {
  return MOEDA.format(valor);
}

/** Recebe um instante ISO-8601. */
export function formatarDataHora(instante: string): string {
  return DATA_HORA.format(new Date(instante));
}

/** Recebe um instante ISO-8601. */
export function formatarDataHoraComSegundos(instante: string): string {
  return DATA_HORA_COM_SEGUNDOS.format(new Date(instante));
}

/** Recebe `AAAA-MM-DD`. Não usa `Date`, que leria meia-noite em UTC e mostraria o dia anterior. */
export function formatarData(data: string): string {
  return data.split('-').reverse().join('/');
}

function criarFormatoDeDataHora(timeStyle: 'short' | 'medium') {
  return new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle, timeZone: 'America/Sao_Paulo' });
}
