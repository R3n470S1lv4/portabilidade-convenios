import { useRef } from 'react';
import type { Operacao } from '../../api/operacoes';
import { AvisoDeErro } from '../../componentes/AvisoDeErro';
import { formatarDataHoraComSegundos } from '../../formatacao';
import { AVISO_DO_ACOMPANHAMENTO } from './textos';
import { useNovaTentativa } from './useNovaTentativa';

type Props = {
  readonly id: string;
  /** Ausente enquanto a operação não foi carregada. */
  readonly acompanhamento: Operacao['acompanhamento'] | undefined;
};

/**
 * Explica por que a operação parou e permite tentar de novo. Deve estar na página desde antes de haver o que
 * avisar: leitores de tela só anunciam o que muda em uma região que já existia.
 */
export function AvisoDoAcompanhamento({ id, acompanhamento }: Props) {
  const situacao = acompanhamento?.situacao;
  const ultimaTentativaEm = acompanhamento?.ultimaTentativaEm ?? null;
  const { enviando, erro, tentar } = useNovaTentativa(id, ultimaTentativaEm);
  const aviso = useRef<HTMLDivElement>(null);

  const textos = situacao && AVISO_DO_ACOMPANHAMENTO[situacao];
  const tentando = situacao === 'NOVA_TENTATIVA' || (textos !== undefined && enviando);
  const parada = textos !== undefined && !tentando;

  function aoClicar() {
    // O botão perde o foco ao ser desabilitado e pode sumir com o aviso.
    aviso.current?.focus();
    tentar();
  }

  return (
    <div ref={aviso} tabIndex={-1} className={parada || tentando ? 'aviso aviso-alerta' : undefined}>
      <div role="status">
        {parada && textos.map((texto) => <p key={texto}>{texto}</p>)}
        {parada && situacao === 'FALHA_INTEGRACAO' && ultimaTentativaEm !== null && (
          <p>{`Última tentativa: ${formatarDataHoraComSegundos(ultimaTentativaEm)}`}</p>
        )}
        {tentando && <p className="so-leitor-de-tela">Tentando...</p>}
      </div>
      {parada && erro && <AvisoDeErro erro={erro} />}
      {(parada || tentando) && (
        <button type="button" disabled={tentando} onClick={aoClicar}>
          {tentando ? 'Tentando...' : 'Tentar de novo'}
        </button>
      )}
    </div>
  );
}
