package br.com.portabilidade.infra.persistencia;

import br.com.portabilidade.aplicacao.porta.ParcelasReservadas;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
class ParcelasReservadasJpa implements ParcelasReservadas {

    private final ParcelaReservadaRepository repositorio;

    ParcelasReservadasJpa(ParcelaReservadaRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public Set<String> buscarIdsPorBeneficiario(String beneficiarioId) {
        return Set.copyOf(repositorio.buscarParcelaIds(beneficiarioId));
    }
}
