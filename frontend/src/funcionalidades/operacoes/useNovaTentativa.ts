import { type MutationKey, useMutation, useMutationState, useQueryClient } from '@tanstack/react-query';
import { useEffect } from 'react';
import { ErroDaApi } from '../../api/erros';
import { type Operacao, tentarNovamente } from '../../api/operacoes';
import { chaveDaOperacao } from './consultas';

/** `ultimaTentativaEm` identifica a falha de onde partiu o clique: o erro dele só vale enquanto ela for a atual. */
export function useNovaTentativa(id: string, ultimaTentativaEm: string | null) {
  const queryClient = useQueryClient();
  const chave = chaveDaOperacao(id);
  const mutationKey = chaveDoEnvio(id);
  const { mutate } = useMutation({
    mutationKey,
    mutationFn: (_ultimaTentativaEm: string | null) => tentarNovamente(id),
    onSuccess: async (aceita) => {
      // Uma consulta que partiu antes do pedido traria de volta a situação antiga.
      await queryClient.cancelQueries({ queryKey: chave });
      queryClient.setQueryData<Operacao>(chave, (atual) => (foiDecidida(atual) ? atual : aceita));
    },
    // O envio só termina depois da busca, para o botão não ser liberado com a situação antiga.
    onError: (falha) => ehOperacaoFinalizada(falha) ? queryClient.invalidateQueries({ queryKey: chave }) : undefined,
  });

  // Lido de todos os envios, e não do `useMutation`, que esquece o seu se o operador sai da tela e volta.
  const ultimoEnvio = useMutationState({ filters: { mutationKey } }).at(-1);
  const erro = ultimoEnvio?.error ?? null;

  // Ao sair, esquece os envios terminados: o erro já visto não deve reaparecer na volta.
  useEffect(() => () => {
    const envios = queryClient.getMutationCache();
    envios.findAll({ mutationKey: chaveDoEnvio(id), predicate: ({ state }) => state.status !== 'pending' })
      .forEach((envio) => envios.remove(envio));
  }, [queryClient, id]);

  function tentar() {
    // O `enviando` só muda no próximo render: não barra o segundo clique de um clique duplo.
    if (queryClient.isMutating({ mutationKey }) === 0) {
      mutate(ultimaTentativaEm);
    }
  }

  const erroVale = erro !== null && !ehOperacaoFinalizada(erro) && ultimoEnvio?.variables === ultimaTentativaEm;

  return { enviando: ultimoEnvio?.status === 'pending', erro: erroVale ? erro : null, tentar };
}

function chaveDoEnvio(id: string): MutationKey {
  return ['nova-tentativa', id];
}

function foiDecidida(operacao: Operacao | undefined): boolean {
  return operacao !== undefined && operacao.status !== 'PENDENTE';
}

function ehOperacaoFinalizada(erro: Error): boolean {
  return erro instanceof ErroDaApi && erro.codigo === 'OPERACAO_FINALIZADA';
}
