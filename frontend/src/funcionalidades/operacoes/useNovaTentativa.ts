import { useIsMutating, useMutation, useQueryClient } from '@tanstack/react-query';
import { ErroDaApi } from '../../api/erros';
import { type Operacao, tentarNovamente } from '../../api/operacoes';
import { chaveDaOperacao } from './consultas';

/** `ultimaTentativaEm` identifica a falha de onde partiu o clique: o erro dele só vale enquanto ela for a atual. */
export function useNovaTentativa(id: string, ultimaTentativaEm: string | null) {
  const queryClient = useQueryClient();
  const chave = chaveDaOperacao(id);
  const mutationKey = ['nova-tentativa', id];
  const { mutate, error, variables } = useMutation({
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

  // Conta também o envio feito antes de o operador sair da tela e voltar.
  const enviando = useIsMutating({ mutationKey }) > 0;

  function tentar() {
    // O `enviando` só muda no próximo render: não barra o segundo clique de um clique duplo.
    if (queryClient.isMutating({ mutationKey }) === 0) {
      mutate(ultimaTentativaEm);
    }
  }

  const erroVale = error !== null && !ehOperacaoFinalizada(error) && variables === ultimaTentativaEm;

  return { enviando, erro: erroVale ? error : null, tentar };
}

function foiDecidida(operacao: Operacao | undefined): boolean {
  return operacao !== undefined && operacao.status !== 'PENDENTE';
}

function ehOperacaoFinalizada(erro: Error): boolean {
  return erro instanceof ErroDaApi && erro.codigo === 'OPERACAO_FINALIZADA';
}
