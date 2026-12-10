package br.com.portabilidade.aplicacao;

import br.com.portabilidade.aplicacao.porta.FalhaCentralException;
import br.com.portabilidade.dominio.agenda.MotivoInelegibilidade;
import br.com.portabilidade.dominio.agenda.Parcela;
import br.com.portabilidade.dominio.operacao.TipoFalha;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Confere na agenda da Central as parcelas pedidas. */
@Component
class SelecaoDeParcelas {

    private final ConsultarAgenda consultarAgenda;

    SelecaoDeParcelas(ConsultarAgenda consultarAgenda) {
        this.consultarAgenda = consultarAgenda;
    }

    /**
     * Devolve as parcelas pedidas, com os dados da agenda.
     *
     * @throws ParcelasInelegiveisException se alguma não puder ser portada, com o motivo de cada uma
     * @throws SemAutorizacaoException se o beneficiário não autorizou nenhum convênio
     * @throws FalhaCentralException se a Central falhar
     */
    List<Parcela> obterElegiveis(String beneficiarioId, List<String> parcelaIds) {
        List<ParcelaAvaliada> agenda = consultarAgenda.consultar(beneficiarioId);
        List<ParcelaRecusada> recusadas = listarRecusadas(agenda, parcelaIds);
        if (!recusadas.isEmpty()) {
            throw new ParcelasInelegiveisException(recusadas);
        }
        return agenda.stream()
                .map(ParcelaAvaliada::parcela)
                .filter(parcela -> parcelaIds.contains(parcela.parcelaId()))
                .toList();
    }

    private static List<ParcelaRecusada> listarRecusadas(List<ParcelaAvaliada> agenda, List<String> parcelaIds) {
        List<ParcelaRecusada> recusadas = new ArrayList<>();
        for (String parcelaId : parcelaIds) {
            Optional<MotivoRecusa> motivo = buscarMotivoDeRecusa(agenda, parcelaId);
            if (motivo.isPresent()) {
                recusadas.add(new ParcelaRecusada(parcelaId, motivo.get()));
            }
        }
        return recusadas;
    }

    private static Optional<MotivoRecusa> buscarMotivoDeRecusa(List<ParcelaAvaliada> agenda, String parcelaId) {
        Optional<ParcelaAvaliada> encontrada = buscarNaAgenda(agenda, parcelaId);
        if (encontrada.isEmpty()) {
            return Optional.of(MotivoRecusa.NAO_ENCONTRADA);
        }
        Optional<MotivoInelegibilidade> motivo = encontrada.get().elegibilidade().motivoInelegibilidade();
        return motivo.map(MotivoRecusa::de);
    }

    private static Optional<ParcelaAvaliada> buscarNaAgenda(List<ParcelaAvaliada> agenda, String parcelaId) {
        List<ParcelaAvaliada> encontradas = agenda.stream()
                .filter(avaliada -> avaliada.parcela().parcelaId().equals(parcelaId))
                .toList();
        // Não há como saber qual delas traz o valor certo.
        boolean duplicada = encontradas.size() > 1;
        if (duplicada) {
            throw new FalhaCentralException(TipoFalha.RESPOSTA_INESPERADA, "parcela duplicada na agenda");
        }
        return encontradas.stream().findFirst();
    }
}
