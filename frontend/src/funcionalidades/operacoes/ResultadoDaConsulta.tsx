import type { UseQueryResult } from '@tanstack/react-query';
import { type ReactNode, useRef } from 'react';
import { ErroDaApi, valeTentarDeNovo } from '../../api/erros';
import { AvisoDeErro } from '../../componentes/AvisoDeErro';

type Props<T> = {
  readonly consulta: UseQueryResult<T>;
  readonly carregando: string;
  /** Mostrado no lugar do erro se a falha sem dados for um 404. */
  readonly naoEncontrado?: ReactNode;
  readonly children: (dados: T) => ReactNode;
};

/** Mostra os dados, o carregamento ou o erro. Com dados na tela, a falha vira só um aviso. */
export function ResultadoDaConsulta<T>({ consulta, carregando, naoEncontrado, children }: Props<T>) {
  const { data, error, isFetching, refetch } = consulta;
  const conteudo = useRef<HTMLDivElement>(null);
  const semDados = data === undefined;

  function tentarDeNovo() {
    // O botão usado some com o aviso.
    conteudo.current?.focus();
    void refetch();
  }

  return (
    <div ref={conteudo} tabIndex={-1}>
      {/* Sempre na página: leitores de tela só anunciam o que muda em uma região que já existia. */}
      <div role="status">
        {semDados && isFetching && <p>{carregando}</p>}
        {!semDados && error && <p className="aviso-discreto">{descreverFalhaNaAtualizacao(error)}</p>}
      </div>
      {semDados && !isFetching && error && (
        naoEncontrado !== undefined && ehNaoEncontrado(error) ? naoEncontrado : (
          <AvisoDeErro erro={error}>
            {valeTentarDeNovo(error) && <button type="button" onClick={tentarDeNovo}>Tentar de novo</button>}
          </AvisoDeErro>
        )
      )}
      {!semDados && children(data)}
    </div>
  );
}

function descreverFalhaNaAtualizacao(erro: Error): string {
  const explicacao = valeTentarDeNovo(erro) ? 'Os dados podem ter mudado; tentando de novo.' : erro.message;
  return `Não foi possível atualizar. ${explicacao}`;
}

function ehNaoEncontrado(erro: Error): boolean {
  return erro instanceof ErroDaApi && erro.codigo === 'OPERACAO_NAO_ENCONTRADA';
}
