import { type QueryKey, useQuery } from '@tanstack/react-query';
import { valeTentarDeNovo } from '../../api/erros';
import { buscarOperacao, buscarOperacoes, type OperacaoDoPainel, type Status } from '../../api/operacoes';

const INTERVALO_EM_MS = 2000;

export function useOperacoes() {
  return useConsultaPeriodica(['operacoes'], buscarOperacoes, (operacoes: readonly OperacaoDoPainel[]) =>
    operacoes.some(estaPendente));
}

export function chaveDaOperacao(id: string): QueryKey {
  return ['operacoes', id];
}

export function useOperacao(id: string) {
  return useConsultaPeriodica(chaveDaOperacao(id), () => buscarOperacao(id), estaPendente);
}

/**
 * Repete a consulta enquanto `deveRepetir`. Se ela falha, repete só se valer a pena, pois os dados na tela
 * podem ter mudado; sem dados, espera o usuário. O TanStack Query não inicia uma consulta com outra em andamento.
 */
function useConsultaPeriodica<T>(chave: QueryKey, consultar: () => Promise<T>, deveRepetir: (dados: T) => boolean) {
  return useQuery<T>({
    queryKey: chave,
    queryFn: consultar,
    refetchInterval: ({ state: { data, error } }) => {
      if (data === undefined) {
        return false;
      }
      const repete = error === null ? deveRepetir(data) : valeTentarDeNovo(error);
      return repete ? INTERVALO_EM_MS : false;
    },
  });
}

function estaPendente({ status }: { readonly status: Status }): boolean {
  return status === 'PENDENTE';
}
