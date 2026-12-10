package br.com.portabilidade.dominio.agenda;

import static br.com.portabilidade.dominio.agenda.MotivoInelegibilidade.DATA_NAO_FUTURA;
import static br.com.portabilidade.dominio.agenda.MotivoInelegibilidade.EM_OPERACAO;
import static br.com.portabilidade.dominio.agenda.MotivoInelegibilidade.STATUS_NAO_ABERTA;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Set;

/** Só pode ser portada a parcela aberta, com desconto a partir de amanhã e fora de outra operação. */
public class PoliticaElegibilidade {

    // O dia do desconto é o do Brasil, qualquer que seja a zona do relógio.
    private static final ZoneId ZONA_DE_BRASILIA = ZoneId.of("America/Sao_Paulo");

    private final Clock relogio;

    public PoliticaElegibilidade(Clock relogio) {
        this.relogio = relogio;
    }

    public Elegibilidade avaliar(Parcela parcela, Set<String> idsDasParcelasReservadas) {
        if (!parcela.estaAberta()) {
            return Elegibilidade.inelegivel(STATUS_NAO_ABERTA);
        }
        if (!parcela.temDescontoDepoisDe(hojeEmBrasilia())) {
            return Elegibilidade.inelegivel(DATA_NAO_FUTURA);
        }
        boolean jaEstaEmOperacao = idsDasParcelasReservadas.contains(parcela.parcelaId());
        if (jaEstaEmOperacao) {
            return Elegibilidade.inelegivel(EM_OPERACAO);
        }
        return Elegibilidade.elegivel();
    }

    private LocalDate hojeEmBrasilia() {
        return LocalDate.ofInstant(relogio.instant(), ZONA_DE_BRASILIA);
    }
}
