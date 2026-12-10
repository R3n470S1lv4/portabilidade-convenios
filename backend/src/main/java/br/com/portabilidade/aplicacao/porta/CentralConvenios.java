package br.com.portabilidade.aplicacao.porta;

import br.com.portabilidade.dominio.agenda.Parcela;
import java.util.List;

public interface CentralConvenios {

    /**
     * Devolve o identificador da autorização, o mesmo se o par já estava autorizado.
     *
     * @throws FalhaCentralException se a Central falhar
     */
    String autorizar(String beneficiarioId, String convenioId);

    /** @throws FalhaCentralException se a Central falhar */
    List<Parcela> consultarAgenda(String beneficiarioId);

    ResultadoRegistro registrar(PedidoPortabilidade pedido);

    ResultadoConsulta consultar(String protocolo);
}
