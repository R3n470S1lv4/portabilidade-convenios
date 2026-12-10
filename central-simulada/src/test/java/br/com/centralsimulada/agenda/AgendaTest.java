package br.com.centralsimulada.agenda;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AgendaTest {

    @ParameterizedTest
    @ValueSource(strings = {"2026-03-01", "2026-01-31", "2026-12-31", "2028-02-29"})
    void dadosIniciaisSaoRelativosAHoje(LocalDate hoje) {
        List<Parcela> parcelas = agendaEm(hoje).doBeneficiario("BENEF-001");

        assertThat(parcelas).extracting(Parcela::parcelaId, Parcela::convenioId, Parcela::status).containsExactly(
                tuple("BENEF-001-P01", "CONV-A", StatusParcela.ABERTA),
                tuple("BENEF-001-P02", "CONV-A", StatusParcela.ABERTA),
                tuple("BENEF-001-P03", "CONV-A", StatusParcela.ABERTA),
                tuple("BENEF-001-P04", "CONV-A", StatusParcela.ABERTA),
                tuple("BENEF-001-P05", "CONV-B", StatusParcela.ABERTA),
                tuple("BENEF-001-P06", "CONV-B", StatusParcela.ABERTA),
                tuple("BENEF-001-P07", "CONV-B", StatusParcela.ABERTA),
                tuple("BENEF-001-P08", "CONV-A", StatusParcela.LIQUIDADA),
                tuple("BENEF-001-P09", "CONV-A", StatusParcela.ABERTA));
        assertThat(parcelas.subList(0, 7))
                .allMatch(p -> YearMonth.from(p.dataDesconto()).isAfter(YearMonth.from(hoje)));
        assertThat(parcelas.get(8).dataDesconto()).isBefore(hoje);
        assertThat(parcelas).allMatch(p -> p.valor().scale() == 2 && p.valor().signum() > 0);
    }

    @ParameterizedTest
    @ValueSource(strings = {"BENEF-CONFIRMA", "BENEF-REJEITA", "BENEF-REJEITA-JA", "BENEF-TIMEOUT", "BENEF-INSTAVEL",
        "BENEF-INDISPONIVEL", "BENEF-LENTO"})
    void cenarioPrevisivelTemSeisParcelasAbertasEFuturasNoConvenioA(String beneficiario) {
        LocalDate hoje = LocalDate.parse("2026-12-31");

        List<Parcela> parcelas = agendaEm(hoje).doBeneficiario(beneficiario);

        assertThat(parcelas).extracting(Parcela::parcelaId).containsExactly(
                beneficiario + "-P01", beneficiario + "-P02", beneficiario + "-P03",
                beneficiario + "-P04", beneficiario + "-P05", beneficiario + "-P06");
        assertThat(parcelas).extracting(Parcela::convenioId).containsOnly("CONV-A");
        assertThat(parcelas).extracting(Parcela::status).containsOnly(StatusParcela.ABERTA);
        assertThat(parcelas).extracting(Parcela::dataDesconto)
                .allMatch(data -> data.isAfter(hoje))
                .doesNotHaveDuplicates();
    }

    private static Agenda agendaEm(LocalDate hoje) {
        return new Agenda(Clock.fixed(hoje.atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
    }
}
