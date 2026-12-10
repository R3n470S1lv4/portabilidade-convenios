import { ErroDaApi } from '../../api/erros';
import { AvisoDeErro } from '../../componentes/AvisoDeErro';
import { descreverMotivo } from './parcelas';
import { ehConflitoDeChave } from './pedido';

// O texto do backend fala em chave de idempotência, que o operador não conhece nem pode mudar.
const MENSAGEM_DE_CONFLITO = 'Este envio entrou em conflito com um anterior. Confirme de novo para enviar um novo pedido.';

type Props = { readonly erro: Error; readonly aoAtualizarAgenda: () => void };

export function ErroDaCriacao({ erro, aoAtualizarAgenda }: Props) {
  if (ehConflitoDeChave(erro)) {
    return <AvisoDeErro erro={erro} mensagem={MENSAGEM_DE_CONFLITO} />;
  }
  if (!(erro instanceof ErroDaApi) || erro.codigo !== 'PARCELA_INELEGIVEL') {
    return <AvisoDeErro erro={erro} />;
  }
  return (
    <AvisoDeErro erro={erro}>
      <ul>
        {erro.parcelas.map(({ parcelaId, motivo }) => (
          <li key={parcelaId}>{`Parcela ${parcelaId}: ${descreverMotivo(motivo)}`}</li>
        ))}
      </ul>
      <button type="button" onClick={aoAtualizarAgenda}>Atualizar agenda</button>
    </AvisoDeErro>
  );
}
