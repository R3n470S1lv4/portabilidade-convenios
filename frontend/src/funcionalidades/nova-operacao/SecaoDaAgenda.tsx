import { useRef } from 'react';
import type { Parcela } from '../../api/agenda';
import { valeTentarDeNovo } from '../../api/erros';
import { AvisoDeErro } from '../../componentes/AvisoDeErro';
import { ErroDaCriacao } from './ErroDaCriacao';
import { FormularioDaOperacao } from './FormularioDaOperacao';
import type { Campo } from './pedido';
import { useNovaOperacao } from './useNovaOperacao';

type Props = {
  readonly beneficiarioId: string;
  /** Ausentes até a primeira consulta terminar bem. */
  readonly parcelas: readonly Parcela[] | undefined;
  /** Instante da consulta que trouxe as parcelas. */
  readonly consultadaEm: number;
  readonly erro: Error | null;
  readonly consultando: boolean;
  readonly aoAtualizar: () => Promise<unknown>;
};

const SEM_PARCELAS: readonly Parcela[] = [];

/** Guarda o que foi preenchido mesmo enquanto a agenda está em erro. Use `key` para recomeçar. */
export function SecaoDaAgenda({ beneficiarioId, parcelas, consultadaEm, erro, consultando, aoAtualizar }: Props) {
  const titulo = useRef<HTMLHeadingElement>(null);
  const formulario = useRef<HTMLFormElement>(null);
  const operacao = useNovaOperacao(beneficiarioId, parcelas ?? SEM_PARCELAS, consultadaEm, focar);
  // Após uma falha, a agenda anterior pode estar desatualizada.
  const agenda = erro === null ? parcelas : undefined;

  function focar(campo: Campo) {
    formulario.current?.querySelector<HTMLInputElement>(`[name="${campo}"]:enabled`)?.focus();
  }

  async function atualizarAgenda() {
    await aoAtualizar();
    // O botão usado some com o aviso.
    titulo.current?.focus();
  }

  return (
    <section>
      <h2 ref={titulo} tabIndex={-1}>Agenda de {beneficiarioId}</h2>
      {/* Sempre na página: leitores de tela só anunciam o que muda em uma região que já existia. */}
      <div role="status">
        {consultando && <p>Consultando a agenda...</p>}
        {!consultando && agenda && <p>{descreverQuantidade(agenda.length)}</p>}
        {operacao.enviando && <p className="so-leitor-de-tela">Enviando...</p>}
      </div>
      {!consultando && erro && <AvisoDeErro erro={erro} />}
      {agenda && agenda.length > 0 && (
        <FormularioDaOperacao
          ref={formulario}
          parcelas={agenda}
          selecionadas={operacao.selecionadas}
          conta={operacao.conta}
          erros={operacao.erros}
          enviando={operacao.enviando}
          consultando={consultando}
          valeTentarDeNovo={operacao.erroGeral !== null && valeTentarDeNovo(operacao.erroGeral)}
          aviso={operacao.erroGeral && (
            <ErroDaCriacao erro={operacao.erroGeral} aoAtualizarAgenda={() => void atualizarAgenda()} />
          )}
          aoAlternarParcela={operacao.alternarParcela}
          aoMudarConta={operacao.mudarConta}
          aoConfirmar={operacao.confirmar}
        />
      )}
    </section>
  );
}

function descreverQuantidade(quantidade: number): string {
  if (quantidade === 0) {
    return 'Nenhum desconto futuro encontrado';
  }
  return quantidade === 1 ? '1 parcela encontrada.' : `${quantidade} parcelas encontradas.`;
}
