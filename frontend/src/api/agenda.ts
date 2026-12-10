import { buscar } from './cliente';

export type MotivoInelegibilidade = 'STATUS_NAO_ABERTA' | 'DATA_NAO_FUTURA' | 'EM_OPERACAO';

export type Parcela = {
  readonly parcelaId: string;
  readonly convenioId: string;
  readonly valor: number;
  readonly dataDesconto: string;
  readonly status: string;
  readonly elegivel: boolean;
  readonly motivoInelegibilidade: MotivoInelegibilidade | null;
};

export type Agenda = { readonly beneficiarioId: string; readonly parcelas: readonly Parcela[] };

export function buscarAgenda(beneficiarioId: string): Promise<Agenda> {
  return buscar<Agenda>(`/beneficiarios/${encodeURIComponent(beneficiarioId)}/agenda`);
}
