import { useSearchParams } from 'react-router';
import { valeTentarDeNovo } from '../../api/erros';
import { Pagina } from '../../componentes/Pagina';
import { normalizarIdentificador, validarIdentificador } from '../../identificador';
import { FormularioDeConsulta } from './FormularioDeConsulta';
import { SecaoDaAgenda } from './SecaoDaAgenda';
import { useAgenda } from './useAgenda';
import { useCriandoOperacao } from './useNovaOperacao';

const PARAMETRO = 'beneficiario';

export function PaginaNovaOperacao() {
  const [parametros, setParametros] = useSearchParams();
  const daUrl = normalizarIdentificador(parametros.get(PARAMETRO) ?? '');
  const beneficiarioId = validarIdentificador(daUrl) === null ? daUrl : null;
  const { data, dataUpdatedAt, error, isFetching, refetch } = useAgenda(beneficiarioId);
  const criando = useCriandoOperacao();

  function consultar(novoId: string) {
    if (novoId === beneficiarioId) {
      void refetch();
    } else {
      setParametros({ [PARAMETRO]: novoId });
    }
  }

  return (
    <Pagina titulo="Nova operação">
      <p>Consulte a agenda do beneficiário, escolha as parcelas e informe a conta de recebimento.</p>
      <FormularioDeConsulta
        beneficiarioDaUrl={daUrl}
        consultando={isFetching}
        bloqueado={criando}
        valeTentarDeNovo={error !== null && valeTentarDeNovo(error)}
        aoConsultar={consultar}
      />
      {beneficiarioId !== null && (
        <SecaoDaAgenda
          key={beneficiarioId}
          beneficiarioId={beneficiarioId}
          parcelas={data?.parcelas}
          consultadaEm={dataUpdatedAt}
          erro={error}
          consultando={isFetching}
          aoAtualizar={refetch}
        />
      )}
    </Pagina>
  );
}
