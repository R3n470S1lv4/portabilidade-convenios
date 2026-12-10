import type { ReactNode, Ref, SubmitEvent } from 'react';
import type { Parcela } from '../../api/agenda';
import type { ContaRecebimento } from '../../api/operacoes';
import { BotaoDeEnvio } from '../../componentes/BotaoDeEnvio';
import { CampoDeTexto } from '../../componentes/CampoDeTexto';
import type { ErrosDosCampos } from '../../errosDosCampos';
import { type Campo, CAMPOS_DA_CONTA, type CampoDaConta } from './pedido';
import { ResumoDaSelecao } from './ResumoDaSelecao';
import { TabelaDeParcelas } from './TabelaDeParcelas';

const ROTULOS: Readonly<Record<CampoDaConta, string>> = { banco: 'Banco', agencia: 'Agência', conta: 'Conta' };

type Props = {
  readonly ref: Ref<HTMLFormElement>;
  readonly parcelas: readonly Parcela[];
  readonly selecionadas: readonly Parcela[];
  readonly conta: ContaRecebimento;
  readonly erros: ErrosDosCampos<Campo>;
  readonly enviando: boolean;
  readonly consultando: boolean;
  readonly valeTentarDeNovo: boolean;
  /** Aviso de falha do envio, junto ao botão. */
  readonly aviso: ReactNode;
  readonly aoAlternarParcela: (parcelaId: string) => void;
  readonly aoMudarConta: (campo: CampoDaConta, valor: string) => void;
  readonly aoConfirmar: () => void;
};

export function FormularioDaOperacao({
  ref, parcelas, selecionadas, conta, erros, enviando, consultando, valeTentarDeNovo, aviso,
  aoAlternarParcela, aoMudarConta, aoConfirmar,
}: Props) {
  // Sem parcela elegível não há o que confirmar.
  const podeCriar = parcelas.some(({ elegivel }) => elegivel);

  function aoEnviar(evento: SubmitEvent) {
    evento.preventDefault();
    aoConfirmar();
  }

  return (
    <form ref={ref} noValidate onSubmit={aoEnviar}>
      <TabelaDeParcelas
        parcelas={parcelas}
        selecionadas={selecionadas}
        erro={erros.parcelaIds}
        bloqueada={enviando}
        aoAlternar={aoAlternarParcela}
      />
      {podeCriar ? <ResumoDaSelecao selecionadas={selecionadas} /> : <p>Nenhuma parcela pode ser portada.</p>}
      {podeCriar && (
        <div className="formulario">
          <h3>Conta de recebimento</h3>
          {CAMPOS_DA_CONTA.map((campo) => (
            <CampoDeTexto
              key={campo}
              nome={campo}
              rotulo={ROTULOS[campo]}
              valor={conta[campo]}
              erro={erros[campo]}
              somenteLeitura={enviando}
              aoMudar={(valor) => aoMudarConta(campo, valor)}
            />
          ))}
          {aviso}
          <BotaoDeEnvio enviando={enviando} bloqueado={consultando}>
            {obterTextoDoBotao(enviando, valeTentarDeNovo)}
          </BotaoDeEnvio>
        </div>
      )}
    </form>
  );
}

function obterTextoDoBotao(enviando: boolean, valeTentarDeNovo: boolean): string {
  if (enviando) {
    return 'Enviando...';
  }
  return valeTentarDeNovo ? 'Tentar de novo' : 'Confirmar operação';
}
