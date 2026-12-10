package br.com.portabilidade.aplicacao;

import br.com.portabilidade.aplicacao.porta.Autorizacoes;
import br.com.portabilidade.aplicacao.porta.CentralConvenios;
import br.com.portabilidade.aplicacao.porta.ParcelasReservadas;
import br.com.portabilidade.dominio.agenda.Parcela;
import br.com.portabilidade.dominio.agenda.PoliticaElegibilidade;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class ConsultarAgenda {

    private final Autorizacoes autorizacoes;
    private final CentralConvenios central;
    private final ParcelasReservadas parcelasReservadas;
    private final PoliticaElegibilidade politicaElegibilidade;

    public ConsultarAgenda(Autorizacoes autorizacoes, CentralConvenios central,
            ParcelasReservadas parcelasReservadas, PoliticaElegibilidade politicaElegibilidade) {
        this.autorizacoes = autorizacoes;
        this.central = central;
        this.parcelasReservadas = parcelasReservadas;
        this.politicaElegibilidade = politicaElegibilidade;
    }

    /**
     * Devolve, em ordem de data, só as parcelas dos convênios autorizados.
     *
     * @throws SemAutorizacaoException se o beneficiário não autorizou nenhum convênio
     * @throws br.com.portabilidade.aplicacao.porta.FalhaCentralException se a Central falhar
     */
    public List<ParcelaAvaliada> consultar(String beneficiarioId) {
        Set<String> conveniosAutorizados = obterConveniosAutorizados(beneficiarioId);
        List<Parcela> agenda = central.consultarAgenda(beneficiarioId);
        // Lidas depois da Central, que pode demorar: assim refletem as reservas feitas nesse meio-tempo.
        Set<String> idsReservados = parcelasReservadas.buscarIdsPorBeneficiario(beneficiarioId);

        return agenda.stream()
                .filter(parcela -> conveniosAutorizados.contains(parcela.convenioId()))
                .sorted(Comparator.comparing(Parcela::dataDesconto))
                .map(parcela -> avaliar(parcela, idsReservados))
                .toList();
    }

    private Set<String> obterConveniosAutorizados(String beneficiarioId) {
        Set<String> conveniosAutorizados = autorizacoes.buscarConveniosAutorizados(beneficiarioId);
        if (conveniosAutorizados.isEmpty()) {
            throw new SemAutorizacaoException();
        }
        return conveniosAutorizados;
    }

    private ParcelaAvaliada avaliar(Parcela parcela, Set<String> idsReservados) {
        return new ParcelaAvaliada(parcela, politicaElegibilidade.avaliar(parcela, idsReservados));
    }
}
