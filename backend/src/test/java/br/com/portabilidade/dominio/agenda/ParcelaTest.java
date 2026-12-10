package br.com.portabilidade.dominio.agenda;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.math.BigDecimal;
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

        assertThatIllegalArgumentException()
                .isThrownBy(() -> new Parcela("P01", "CONV-A", comTresCasas, DATA, "ABERTA"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    void recusaTextoAusente(String ausente) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new Parcela(ausente, "CONV-A", BigDecimal.TEN, DATA, "ABERTA"));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new Parcela("P01", ausente, BigDecimal.TEN, DATA, "ABERTA"));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new Parcela("P01", "CONV-A", BigDecimal.TEN, DATA, ausente));
    }

    @Test
    void recusaValorOuDataAusente() {
        BigDecimal semValor = null;
        LocalDate semData = null;

        assertThatIllegalArgumentException()
                .isThrownBy(() -> new Parcela("P01", "CONV-A", semValor, DATA, "ABERTA"));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new Parcela("P01", "CONV-A", BigDecimal.TEN, semData, "ABERTA"));
    }
}
