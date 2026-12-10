import { ehProblema, ErroDaApi, ServidorInacessivel } from './erros';

const BASE = '/api';

export type Resposta<T> = { readonly status: number; readonly corpo: T };

/** GET. Devolve o corpo e falha como `enviar`. */
export async function buscar<T>(caminho: string): Promise<T> {
  const { corpo } = await chamar<T>(caminho, { method: 'GET' });
  return corpo;
}

/** POST com corpo JSON. Falha com `ErroDaApi` ou `ServidorInacessivel`. */
export function enviar<T>(
  caminho: string,
  corpo: unknown,
  cabecalhos: Readonly<Record<string, string>> = {},
): Promise<Resposta<T>> {
  return chamar<T>(caminho, {
    method: 'POST',
    headers: { ...cabecalhos, 'Content-Type': 'application/json' },
    body: JSON.stringify(corpo),
  });
}

async function chamar<T>(caminho: string, opcoes: RequestInit): Promise<Resposta<T>> {
  const { ok, status, corpo } = await obterJson(caminho, opcoes);
  if (ok) {
    // O formato do sucesso é garantido pelo contrato da API, não conferido aqui.
    return { status, corpo: corpo as T };
  }
  throw ehProblema(corpo) ? new ErroDaApi(status, corpo) : new ServidorInacessivel();
}

async function obterJson(caminho: string, opcoes: RequestInit) {
  try {
    const resposta = await fetch(BASE + caminho, opcoes);
    const corpo: unknown = await resposta.json();
    return { ok: resposta.ok, status: resposta.status, corpo };
  } catch (causa) {
    throw new ServidorInacessivel(causa);
  }
}
