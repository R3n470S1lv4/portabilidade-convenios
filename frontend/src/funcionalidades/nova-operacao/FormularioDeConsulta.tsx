import { type SubmitEvent, useState } from 'react';
import { BotaoDeEnvio } from '../../componentes/BotaoDeEnvio';
import { CampoDeTexto } from '../../componentes/CampoDeTexto';
import { useErrosDosCampos } from '../../componentes/useErrosDosCampos';
import { type ErrosDosCampos, reunirErros, temErros } from '../../errosDosCampos';
import { normalizarIdentificador, validarIdentificador } from '../../identificador';

const CAMPOS = ['beneficiarioId'] as const;

type Campo = (typeof CAMPOS)[number];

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
  const { formulario, erros, definirErros, mostrarErros, limparErro } = useErrosDosCampos(
    CAMPOS,
    validarDaUrl(beneficiarioDaUrl),
  );
  const [daUrl, setDaUrl] = useState(beneficiarioDaUrl);
  const [digitado, setDigitado] = useState(beneficiarioDaUrl);
  // A consulta feita ao abrir a página não deve trazer o foco para o botão.
  const [pedidaAqui, setPedidaAqui] = useState(false);

  // O endereço muda também pelos botões do navegador e pelo menu.
  if (daUrl !== beneficiarioDaUrl) {
    setDaUrl(beneficiarioDaUrl);
    setDigitado(beneficiarioDaUrl);
    definirErros(validarDaUrl(beneficiarioDaUrl));
  }

  function aoEnviar(evento: SubmitEvent) {
    evento.preventDefault();
    const beneficiarioId = normalizarIdentificador(digitado);
    const novosErros = validar(beneficiarioId);
    mostrarErros(novosErros);
    if (temErros(novosErros)) {
      return;
    }
    setPedidaAqui(true);
    aoConsultar(beneficiarioId);
  }

  function aoMudar(valor: string) {
    setDigitado(valor);
    limparErro('beneficiarioId');
  }

  return (
    <form ref={formulario} className="formulario" noValidate onSubmit={aoEnviar}>
      <CampoDeTexto
        nome="beneficiarioId"
        rotulo="Beneficiário"
        valor={digitado}
        erro={erros.beneficiarioId}
        somenteLeitura={consultando || bloqueado}
        aoMudar={aoMudar}
      />
      <BotaoDeEnvio enviando={consultando && pedidaAqui} bloqueado={consultando || bloqueado}>
        {obterTextoDoBotao(consultando, valeTentarDeNovo)}
      </BotaoDeEnvio>
    </form>
  );
}

function validar(beneficiarioId: string): ErrosDosCampos<Campo> {
  return reunirErros(CAMPOS, () => validarIdentificador(beneficiarioId));
}

function validarDaUrl(beneficiarioId: string): ErrosDosCampos<Campo> {
  return beneficiarioId === '' ? {} : validar(beneficiarioId);
}

function obterTextoDoBotao(consultando: boolean, valeTentarDeNovo: boolean): string {
  if (consultando) {
    return 'Consultando...';
  }
  return valeTentarDeNovo ? 'Tentar de novo' : 'Consultar agenda';
}
