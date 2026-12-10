import { Link } from 'react-router';
import type { RegistroDeAutorizacao } from '../../api/autorizacoes';

type Props = { readonly registro: RegistroDeAutorizacao };

export function ResultadoDoRegistro({ registro: { autorizacao, jaExistia } }: Props) {
  const { autorizacaoId, beneficiarioId, convenioId } = autorizacao;
  return (
    <div className="aviso aviso-sucesso">
      <p>
        {jaExistia ? 'Esta autorização já existia.' : 'Autorização registrada.'}
        {' '}Beneficiário {beneficiarioId}, convênio {convenioId}.
      </p>
      <p>Identificador da autorização: <strong className="identificador">{autorizacaoId}</strong></p>
      <Link to={`/operacoes/nova?beneficiario=${encodeURIComponent(beneficiarioId)}`}>
        Criar operação para {beneficiarioId}
      </Link>
    </div>
  );
}
