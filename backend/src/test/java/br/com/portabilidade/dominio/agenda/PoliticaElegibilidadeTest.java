package br.com.portabilidade.dominio.agenda;

import static br.com.portabilidade.dominio.agenda.MotivoInelegibilidade.DATA_NAO_FUTURA;
import static br.com.portabilidade.dominio.agenda.MotivoInelegibilidade.EM_OPERACAO;
import static br.com.portabilidade.dominio.agenda.MotivoInelegibilidade.STATUS_NAO_ABERTA;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class PoliticaElegibilidadeTest {

    private static final Instant MEIO_DIA_EM_BRASILIA = Instant.parse("2030-01-10T15:00:00Z");
    private static final LocalDate HOJE = LocalDate.of(2030, 1, 10);
    private static final LocalDate AMANHA = HOJE.plusDays(1);
    private static final Set<String> SEM_RESERVAS = Set.of();
    private static final Set<String> P01_RESERVADA = Set.of("P01");

    private final PoliticaElegibilidade politica = politicaEm(MEIO_DIA_EM_BRASILIA);

    @Test
    void parcelaAbertaFuturaENaoReservadaEhElegivel() {
        Elegibilidade elegibilidade = politica.avaliar(parcela("ABERTA", AMANHA), Set.of("P99"));

        assertThat(elegibilidade).isEqualTo(Elegibilidade.elegivel());
        assertThat(elegibilidade.motivoInelegibilidade()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"LIQUIDADA", "aberta", "STATUS_NOVO_DA_CENTRAL"})
    void parcelaComOutroStatusEhInelegivel(String status) {
        Elegibilidade elegibilidade = politica.avaliar(parcela(status, AMANHA), SEM_RESERVAS);

        assertThat(elegibilidade.motivoInelegibilidade()).contains(STATUS_NAO_ABERTA);
    }

    @ParameterizedTest
    @ValueSource(strings = {"2030-01-09", "2030-01-10"})
    void parcelaDeOntemOuDeHojeEhInelegivel(LocalDate data) {
        Elegibilidade elegibilidade = politica.avaliar(parcela("ABERTA", data), SEM_RESERVAS);

        assertThat(elegibilidade.motivoInelegibilidade()).contains(DATA_NAO_FUTURA);
    }

    @Test
    void parcelaReservadaEhInelegivel() {
        Elegibilidade elegibilidade = politica.avaliar(parcela("ABERTA", AMANHA), P01_RESERVADA);

        assertThat(elegibilidade.motivoInelegibilidade()).contains(EM_OPERACAO);
    }

    @Test
    void statusPrevaleceSobreOsDemaisMotivos() {
        Elegibilidade elegibilidade = politica.avaliar(parcela("LIQUIDADA", HOJE), P01_RESERVADA);

        assertThat(elegibilidade.motivoInelegibilidade()).contains(STATUS_NAO_ABERTA);
    }

    @Test
    void dataPrevaleceSobreAReserva() {
        Elegibilidade elegibilidade = politica.avaliar(parcela("ABERTA", HOJE), P01_RESERVADA);

        assertThat(elegibilidade.motivoInelegibilidade()).contains(DATA_NAO_FUTURA);
    }

    // Brasília está 3 horas atrás de UTC: o dia 11 só começa às 03:00 UTC.
    @ParameterizedTest
    @CsvSource({"2030-01-11T02:59:59Z, true", "2030-01-11T03:00:00Z, false"})
    void parcelaDoDia11DeixaDeSerElegivelNaViradaDoDiaEmBrasilia(Instant agora, boolean esperadoElegivel) {
        Parcela doDia11 = parcela("ABERTA", LocalDate.of(2030, 1, 11));

        Elegibilidade elegibilidade = politicaEm(agora).avaliar(doDia11, SEM_RESERVAS);

        assertThat(elegibilidade.motivoInelegibilidade().isEmpty()).isEqualTo(esperadoElegivel);
    }

    private static PoliticaElegibilidade politicaEm(Instant agora) {
        return new PoliticaElegibilidade(Clock.fixed(agora, ZoneOffset.UTC));
    }

    private static Parcela parcela(String status, LocalDate dataDesconto) {
        return new Parcela("P01", "CONV-A", BigDecimal.TEN, dataDesconto, status);
    }
}
