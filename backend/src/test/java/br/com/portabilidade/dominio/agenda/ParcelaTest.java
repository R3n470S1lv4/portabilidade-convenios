package br.com.portabilidade.dominio.agenda;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.junit.jupiter.api.Assertions.assertTimeout;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ParcelaTest {

    private static final LocalDate DATA = LocalDate.of(2030, 1, 10);

    @ParameterizedTest
    @CsvSource({"150, 150.00", "150.5, 150.50", "150.500, 150.50"})
    void guardaOValorComDuasCasas(BigDecimal recebido, BigDecimal esperado) {
        Parcela parcela = new Parcela("P01", "CONV-A", recebido, DATA, "ABERTA");

        assertThat(parcela.valor()).isEqualTo(esperado);
    }

    @Test
    void recusaValorQueExigeArredondamento() {
        BigDecimal comTresCasas = new BigDecimal("150.505");

        assertThatExceptionOfType(ParcelaInvalidaException.class)
                .isThrownBy(() -> new Parcela("P01", "CONV-A", comTresCasas, DATA, "ABERTA"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    void recusaTextoAusente(String ausente) {
        assertThatExceptionOfType(ParcelaInvalidaException.class)
                .isThrownBy(() -> new Parcela(ausente, "CONV-A", BigDecimal.TEN, DATA, "ABERTA"));
        assertThatExceptionOfType(ParcelaInvalidaException.class)
                .isThrownBy(() -> new Parcela("P01", ausente, BigDecimal.TEN, DATA, "ABERTA"));
        assertThatExceptionOfType(ParcelaInvalidaException.class)
                .isThrownBy(() -> new Parcela("P01", "CONV-A", BigDecimal.TEN, DATA, ausente));
    }

    @ParameterizedTest
    @ValueSource(strings = {"P/01", "P 01", " P01", "P01 ", "P.01", "parcela-ã", "P01\n",
        "PPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPP"})
    void recusaParcelaIdForaDoFormato(String invalido) {
        assertThatExceptionOfType(ParcelaInvalidaException.class)
                .isThrownBy(() -> new Parcela(invalido, "CONV-A", BigDecimal.TEN, DATA, "ABERTA"))
                .withMessageNotContaining(invalido);
    }

    @ParameterizedTest
    @ValueSource(strings = {"P", "Parcela_01-a", "PPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPP"})
    void aceitaParcelaIdNoFormato(String valido) {
        Parcela parcela = new Parcela(valido, "CONV-A", BigDecimal.TEN, DATA, "ABERTA");

        assertThat(parcela.parcelaId()).isEqualTo(valido);
    }

    @Test
    void recusaValorOuDataAusente() {
        BigDecimal semValor = null;
        LocalDate semData = null;

        assertThatExceptionOfType(ParcelaInvalidaException.class)
                .isThrownBy(() -> new Parcela("P01", "CONV-A", semValor, DATA, "ABERTA"));
        assertThatExceptionOfType(ParcelaInvalidaException.class)
                .isThrownBy(() -> new Parcela("P01", "CONV-A", BigDecimal.TEN, semData, "ABERTA"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1e50000000", "1e-50000000", "0e50000000", "0e-50000000", "1e2147483647"})
    void recusaRapidamenteValorComExpoenteExcessivo(BigDecimal valor) {
        assertTimeout(Duration.ofSeconds(2), () -> assertThatExceptionOfType(ParcelaInvalidaException.class)
                .isThrownBy(() -> parcelaAberta(valor)));
    }

    @Test
    void aceitaNoMaximoTrezeDigitosInteiros() {
        BigDecimal comTrezeDigitos = new BigDecimal("9999999999999.99");
        BigDecimal comQuatorzeDigitos = new BigDecimal("10000000000000.00");

        assertThat(parcelaAberta(comTrezeDigitos).valor()).isEqualTo(comTrezeDigitos);
        assertThatExceptionOfType(ParcelaInvalidaException.class).isThrownBy(() -> parcelaAberta(comQuatorzeDigitos));
    }

    @Test
    void parcelaAbertaRecusaValorZero() {
        assertThatExceptionOfType(ParcelaInvalidaException.class).isThrownBy(() -> parcelaAberta(BigDecimal.ZERO));
    }

    @Test
    void parcelaAbertaAceitaOMenorValorPositivo() {
        BigDecimal umCentavo = new BigDecimal("0.01");

        assertThat(parcelaAberta(umCentavo).valor()).isEqualTo(umCentavo);
    }

    @Test
    void parcelaNaoAbertaAceitaValorZero() {
        Parcela liquidada = new Parcela("P01", "CONV-A", BigDecimal.ZERO, DATA, "LIQUIDADA");

        assertThat(liquidada.valor()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ABERTA", "LIQUIDADA", "OUTRO"})
    void recusaValorNegativoEmQualquerStatus(String status) {
        BigDecimal negativo = new BigDecimal("-0.01");

        assertThatExceptionOfType(ParcelaInvalidaException.class)
                .isThrownBy(() -> new Parcela("P01", "CONV-A", negativo, DATA, status));
    }

    private static Parcela parcelaAberta(BigDecimal valor) {
        return new Parcela("P01", "CONV-A", valor, DATA, "ABERTA");
    }
}
