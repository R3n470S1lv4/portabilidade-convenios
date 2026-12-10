const MOEDA = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });

const DATA_HORA = new Intl.DateTimeFormat('pt-BR', {
  dateStyle: 'short',
  timeStyle: 'short',
  timeZone: 'America/Sao_Paulo',
});

export function formatarMoeda(valor: number): string {
  return MOEDA.format(valor);
}

/** Recebe um instante ISO-8601. */
export function formatarDataHora(instante: string): string {
  return DATA_HORA.format(new Date(instante));
}

/** Recebe `AAAA-MM-DD`. Não usa `Date`, que leria meia-noite em UTC e mostraria o dia anterior. */
export function formatarData(data: string): string {
  return data.split('-').reverse().join('/');
}
