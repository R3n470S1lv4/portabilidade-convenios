import { type SubmitEvent, useRef, useState } from 'react';
import { flushSync } from 'react-dom';
import { BotaoDeEnvio } from '../../componentes/BotaoDeEnvio';
import { CampoDeTexto } from '../../componentes/CampoDeTexto';
import { normalizarIdentificador, validarIdentificador } from '../../identificador';

type Props = {
  /** Beneficiário do endereço da página. Vazio se não há. */
  readonly beneficiarioDaUrl: string;
  readonly consultando: boolean;
  readonly bloqueado: boolean;
  readonly valeTentarDeNovo: boolean;
  readonly aoConsultar: (beneficiarioId: string) => void;
};

export function FormularioDeConsulta({
  beneficiarioDaUrl, consultando, bloqueado, valeTentarDeNovo, aoConsultar,
}: Props) {
  const formulario = useRef<HTMLFormElement>(null);
  const [daUrl, setDaUrl] = useState(beneficiarioDaUrl);
  const [digitado, setDigitado] = useState(beneficiarioDaUrl);
  const [erro, setErro] = useState(() => validarDaUrl(beneficiarioDaUrl));
  // A consulta feita ao abrir a página não deve trazer o foco para o botão.
  const [pedidaAqui, setPedidaAqui] = useState(false);

  // O endereço muda também pelos botões do navegador e pelo menu.
  if (daUrl !== beneficiarioDaUrl) {
    setDaUrl(beneficiarioDaUrl);
    setDigitado(beneficiarioDaUrl);
    setErro(validarDaUrl(beneficiarioDaUrl));
  }

  function aoEnviar(evento: SubmitEvent) {
    evento.preventDefault();
    const beneficiarioId = normalizarIdentificador(digitado);
    const novoErro = validarIdentificador(beneficiarioId);
    if (novoErro === null) {
      setErro(null);
      setPedidaAqui(true);
      aoConsultar(beneficiarioId);
      return;
    }
    // Como em useNovaOperacao: recria o alerta e o aplica antes do foco.
    flushSync(() => setErro(null));
    flushSync(() => setErro(novoErro));
    formulario.current?.querySelector('input')?.focus();
  }

  function aoMudar(valor: string) {
    setDigitado(valor);
    setErro(null);
  }

  return (
    <form ref={formulario} className="formulario" noValidate onSubmit={aoEnviar}>
      <CampoDeTexto
        nome="beneficiarioId"
        rotulo="Beneficiário"
        valor={digitado}
        erro={erro ?? undefined}
        somenteLeitura={consultando || bloqueado}
        aoMudar={aoMudar}
      />
      <BotaoDeEnvio enviando={consultando && pedidaAqui} bloqueado={consultando || bloqueado}>
        {obterTextoDoBotao(consultando, valeTentarDeNovo)}
      </BotaoDeEnvio>
    </form>
  );
}

function validarDaUrl(beneficiarioId: string): string | null {
  return beneficiarioId === '' ? null : validarIdentificador(beneficiarioId);
}

function obterTextoDoBotao(consultando: boolean, valeTentarDeNovo: boolean): string {
  if (consultando) {
    return 'Consultando...';
  }
  return valeTentarDeNovo ? 'Tentar de novo' : 'Consultar agenda';
}
