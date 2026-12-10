import type { SubmitEvent } from 'react';
import type { Parcela } from '../../api/agenda';
import { valeTentarDeNovo } from '../../api/erros';
import { BotaoDeEnvio } from '../../componentes/BotaoDeEnvio';
import { CampoDeTexto } from '../../componentes/CampoDeTexto';
import { ErroDaCriacao } from './ErroDaCriacao';
import { CAMPOS_DA_CONTA, type CampoDaConta } from './pedido';
import { ResumoDaSelecao } from './ResumoDaSelecao';
import { TabelaDeParcelas } from './TabelaDeParcelas';
import type { NovaOperacao } from './useNovaOperacao';

const ROTULOS: Readonly<Record<CampoDaConta, string>> = { banco: 'Banco', agencia: 'Agência', conta: 'Conta' };

type Props = {
  readonly parcelas: readonly Parcela[];
  readonly operacao: NovaOperacao;
  readonly consultando: boolean;
  readonly aoAtualizarAgenda: () => void;
};

export function FormularioDaOperacao({ parcelas, operacao, consultando, aoAtualizarAgenda }: Props) {
  const { formulario, selecionadas, conta, erros, erroGeral, enviando } = operacao;
  // Sem parcela elegível não há o que confirmar.
  const podeCriar = parcelas.some(({ elegivel }) => elegivel);

  function aoEnviar(evento: SubmitEvent) {
    evento.preventDefault();
    operacao.confirmar();
  }

  return (
    <form ref={formulario} noValidate onSubmit={aoEnviar}>
      <TabelaDeParcelas
        parcelas={parcelas}
        selecionadas={selecionadas}
        erro={erros.parcelaIds}
        bloqueada={enviando}
        aoAlternar={operacao.alternarParcela}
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
              aoMudar={(valor) => operacao.mudarConta(campo, valor)}
            />
          ))}
          {erroGeral && <ErroDaCriacao erro={erroGeral} aoAtualizarAgenda={aoAtualizarAgenda} />}
          <BotaoDeEnvio enviando={enviando} bloqueado={consultando}>
            {obterTextoDoBotao(enviando, erroGeral)}
          </BotaoDeEnvio>
        </div>
      )}
    </form>
  );
}

function obterTextoDoBotao(enviando: boolean, erro: Error | null): string {
  if (enviando) {
    return 'Enviando...';
  }
  return erro && valeTentarDeNovo(erro) ? 'Tentar de novo' : 'Confirmar operação';
}
