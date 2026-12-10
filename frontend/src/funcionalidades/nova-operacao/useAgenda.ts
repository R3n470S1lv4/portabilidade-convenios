import { skipToken, useQuery } from '@tanstack/react-query';
import { buscarAgenda } from '../../api/agenda';

/** Sem beneficiário, não consulta. A agenda muda a cada operação, então não fica em cache ao sair dela. */
export function useAgenda(beneficiarioId: string | null) {
  return useQuery({
    queryKey: ['agenda', beneficiarioId],
    queryFn: beneficiarioId === null ? skipToken : () => buscarAgenda(beneficiarioId),
    gcTime: 0,
  });
}
