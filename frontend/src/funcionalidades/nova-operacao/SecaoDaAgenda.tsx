import { useRef } from 'react';
import type { Parcela } from '../../api/agenda';
import { AvisoDeErro } from '../../componentes/AvisoDeErro';
import { FormularioDaOperacao } from './FormularioDaOperacao';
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
  const operacao = useNovaOperacao(beneficiarioId, parcelas ?? SEM_PARCELAS, consultadaEm);
  // Após uma falha, a agenda anterior pode estar desatualizada.
  const agenda = erro === null ? parcelas : undefined;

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
          parcelas={agenda}
          operacao={operacao}
          consultando={consultando}
          aoAtualizarAgenda={() => void atualizarAgenda()}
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
