import { type SubmitEvent, useRef } from 'react';
import { valeTentarDeNovo } from '../../api/erros';
import { BotaoDeEnvio } from '../../componentes/BotaoDeEnvio';
import { CampoDeTexto } from '../../componentes/CampoDeTexto';
import { Pagina } from '../../componentes/Pagina';
import type { Campo } from './pedido';
import { ResultadoDoRegistro } from './ResultadoDoRegistro';
import { useRegistroDeAutorizacao } from './useRegistroDeAutorizacao';

export function PaginaAutorizacao() {
  const formulario = useRef<HTMLFormElement>(null);
  const { valores, erros, registro, erroGeral, enviando, mudar, enviar } = useRegistroDeAutorizacao(focar);

  function focar(campo: Campo) {
    formulario.current?.querySelector<HTMLInputElement>(`[name="${campo}"]`)?.focus();
  }

  function aoEnviar(evento: SubmitEvent) {
    evento.preventDefault();
    enviar();
  }

  return (
    <Pagina titulo="Registrar autorização">
      <p>Registre que o beneficiário autorizou a consulta e a portabilidade das parcelas do convênio.</p>
      <form ref={formulario} className="formulario" noValidate onSubmit={aoEnviar}>
        <CampoDeTexto
          nome="beneficiarioId"
          rotulo="Beneficiário"
          valor={valores.beneficiarioId}
          erro={erros.beneficiarioId}
          somenteLeitura={enviando}
          aoMudar={(valor) => mudar('beneficiarioId', valor)}
        />
        <CampoDeTexto
          nome="convenioId"
          rotulo="Convênio"
          valor={valores.convenioId}
          erro={erros.convenioId}
          somenteLeitura={enviando}
          aoMudar={(valor) => mudar('convenioId', valor)}
        />
        {erroGeral && <p role="alert" className="aviso aviso-erro">{erroGeral.message}</p>}
        <BotaoDeEnvio enviando={enviando}>{obterTextoDoBotao(enviando, erroGeral)}</BotaoDeEnvio>
      </form>
      {/* Sempre na página: leitores de tela só anunciam o que muda em uma região que já existia. */}
      <div role="status">
        {enviando && <p className="so-leitor-de-tela">Registrando...</p>}
        {registro && <ResultadoDoRegistro registro={registro} />}
      </div>
    </Pagina>
  );
}

function obterTextoDoBotao(enviando: boolean, erro: Error | null): string {
  if (enviando) {
    return 'Registrando...';
  }
  return erro && valeTentarDeNovo(erro) ? 'Tentar de novo' : 'Registrar autorização';
}
