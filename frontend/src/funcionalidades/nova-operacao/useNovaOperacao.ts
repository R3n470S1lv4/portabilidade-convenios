import { useIsMutating, useMutation } from '@tanstack/react-query';
import { useRef, useState } from 'react';
import { flushSync } from 'react-dom';
import { useNavigate } from 'react-router';
import type { Parcela } from '../../api/agenda';
import { type ContaRecebimento, criarOperacao } from '../../api/operacoes';
import {
  type Campo,
  type CampoDaConta,
  type ErrosDosCampos,
  ehConflitoDeChave,
  type Intencao,
  montarPedido,
  obterErrosDosCampos,
  obterIntencao,
  obterPrimeiroCampoComErro,
  validarPedido,
} from './pedido';

type Envio = Intencao & { readonly consultadaEm: number };

const CRIAR_OPERACAO = ['criar-operacao'];

export function useCriandoOperacao(): boolean {
  return useIsMutating({ mutationKey: CRIAR_OPERACAO }) > 0;
}

/**
 * Seleção, conta e envio. `consultadaEm` identifica a consulta de onde vieram as parcelas. `aoInvalidar` recebe o primeiro campo com erro, da tela ou do backend.
 */
export function useNovaOperacao(
  beneficiarioId: string,
  parcelas: readonly Parcela[],
  consultadaEm: number,
  aoInvalidar: (campo: Campo) => void,
) {
  const navegar = useNavigate();
  const [idsMarcados, setIdsMarcados] = useState<ReadonlySet<string>>(new Set());
  const [conta, setConta] = useState<ContaRecebimento>({ banco: '', agencia: '', conta: '' });
  const [erros, setErros] = useState<ErrosDosCampos>({});
  const intencao = useRef<Intencao | null>(null);
  // O `isPending` só muda no próximo render: não barra o segundo clique de um clique duplo.
  const emEnvio = useRef(false);
  const { mutate, reset, error, variables, isPending } = useMutation({
    mutationKey: CRIAR_OPERACAO,
    mutationFn: ({ pedido, chave }: Envio) => criarOperacao(pedido, chave),
    gcTime: 0, // A conta não fica na memória depois do envio.
  });

  const selecionadas = parcelas.filter(({ parcelaId, elegivel }) => elegivel && idsMarcados.has(parcelaId));

  // Desmarca a parcela que deixou de ser elegível: se voltasse a ser, reapareceria marcada sem o operador pedir.
  const idsSelecionados = new Set(selecionadas.map(({ parcelaId }) => parcelaId));
  if (idsSelecionados.size !== idsMarcados.size) {
    setIdsMarcados(idsSelecionados);
  }

  function mostrarErros(novosErros: ErrosDosCampos): boolean {
    const campo = obterPrimeiroCampoComErro(novosErros);
    // Aplicados já, para o campo receber o foco com o erro associado. A limpeza antes recria os alertas:
    // sem ela, uma mensagem igual à anterior não seria anunciada.
    flushSync(() => setErros({}));
    flushSync(() => setErros(novosErros));
    if (campo === undefined) {
      return false;
    }
    aoInvalidar(campo);
    return true;
  }

  /** O erro é do pedido enviado, não do que está sendo editado. A intenção fica, e com ela a chave. */
  function esquecerErro() {
    // Com o envio em andamento, o `reset` descartaria a resposta.
    if (!emEnvio.current) {
      reset();
    }
  }

  function alternarParcela(parcelaId: string) {
    setIdsMarcados((atuais) => {
      const novos = new Set(atuais);
      if (!novos.delete(parcelaId)) {
        novos.add(parcelaId);
      }
      return novos;
    });
    setErros((atuais) => ({ ...atuais, parcelaIds: undefined }));
    esquecerErro();
  }

  function mudarConta(campo: CampoDaConta, valor: string) {
    setConta((atual) => ({ ...atual, [campo]: valor }));
    setErros((atuais) => ({ ...atuais, [campo]: undefined }));
    esquecerErro();
  }

  function confirmar() {
    if (emEnvio.current) {
      return;
    }
    const pedido = montarPedido(beneficiarioId, selecionadas.map(({ parcelaId }) => parcelaId), conta);
    if (mostrarErros(validarPedido(pedido))) {
      reset();
      return;
    }
    const atual = obterIntencao(intencao.current, pedido);
    intencao.current = atual;
    emEnvio.current = true;
    // Passados ao `mutate`, e não ao `useMutation`, para não navegar se o operador já saiu da tela.
    mutate({ ...atual, consultadaEm }, {
      onSuccess: ({ id }) => navegar(`/operacoes/${encodeURIComponent(id)}`),
      onError: tratarFalha,
    });
  }

  function tratarFalha(falha: Error) {
    emEnvio.current = false;
    if (ehConflitoDeChave(falha)) {
      intencao.current = null;
    }
    mostrarErros(obterErrosDosCampos(falha));
  }

  // O erro que aponta campos já aparece neles.
  const erroEhDosCampos = error !== null && obterPrimeiroCampoComErro(obterErrosDosCampos(error)) !== undefined;

  // A agenda mudou depois: o erro pode não valer mais.
  const erroEhDeOutraAgenda = variables?.consultadaEm !== consultadaEm;

  return {
    selecionadas,
    conta,
    erros,
    erroGeral: erroEhDosCampos || erroEhDeOutraAgenda ? null : error,
    enviando: isPending,
    alternarParcela,
    mudarConta,
    confirmar,
  };
}
