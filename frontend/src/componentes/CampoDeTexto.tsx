import { useId } from 'react';

type Props = {
  readonly nome: string;
  readonly rotulo: string;
  readonly valor: string;
  readonly erro?: string | undefined;
  readonly somenteLeitura?: boolean;
  readonly aoMudar: (valor: string) => void;
};

export function CampoDeTexto({ nome, rotulo, valor, erro, somenteLeitura, aoMudar }: Props) {
  const id = useId();
  const idDoErro = `${id}-erro`;
  return (
    <div className="campo">
      <label htmlFor={id}>{rotulo}</label>
      <input
        id={id}
        name={nome}
        value={valor}
        onChange={(evento) => aoMudar(evento.target.value)}
        readOnly={somenteLeitura}
        autoComplete="off"
        aria-invalid={erro !== undefined}
        aria-describedby={erro === undefined ? undefined : idDoErro}
      />
      {erro !== undefined && <p id={idDoErro} role="alert" className="campo-erro">{erro}</p>}
    </div>
  );
}
