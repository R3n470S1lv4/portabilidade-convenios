import type { ReactNode } from 'react';
import { Link } from 'react-router';
import { ErroDaApi } from '../api/erros';

type Props = {
  readonly erro: Error;
  readonly mensagem?: string;
  readonly children?: ReactNode;
};

/** Mostra a falha de uma chamada à API. Se falta autorização, leva ao registro. */
export function AvisoDeErro({ erro, mensagem = erro.message, children }: Props) {
  const faltaAutorizacao = erro instanceof ErroDaApi && erro.codigo === 'SEM_AUTORIZACAO';
  return (
    <div role="alert" className="aviso aviso-erro">
      <p>{mensagem}</p>
      {faltaAutorizacao && <Link to="/autorizacoes">Registrar autorização</Link>}
      {children}
    </div>
  );
}
