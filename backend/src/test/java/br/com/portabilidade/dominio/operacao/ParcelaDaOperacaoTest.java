package br.com.portabilidade.dominio.operacao;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ParcelaDaOperacaoTest {

    private static final LocalDate DATA = LocalDate.of(2030, 1, 10);

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    void recusaIdentificadorAusente(String ausente) {
        assertThatExceptionOfType(ParcelaDaOperacaoInvalidaException.class)
                .isThrownBy(() -> new ParcelaDaOperacao(ausente, "CONV-A", BigDecimal.TEN, DATA))
                .withMessageContaining("parcelaId");
        assertThatExceptionOfType(ParcelaDaOperacaoInvalidaException.class)
                .isThrownBy(() -> new ParcelaDaOperacao("P01", ausente, BigDecimal.TEN, DATA))
                .withMessageContaining("convenioId");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"0", "-0.01"})
    void recusaValorAusenteOuNaoPositivo(BigDecimal invalido) {
        assertThatExceptionOfType(ParcelaDaOperacaoInvalidaException.class)
                .isThrownBy(() -> new ParcelaDaOperacao("P01", "CONV-A", invalido, DATA))
                .withMessageContaining("valor");
    }

    @Test
    void recusaDataAusente() {
        LocalDate semData = null;

        assertThatExceptionOfType(ParcelaDaOperacaoInvalidaException.class)
                .isThrownBy(() -> new ParcelaDaOperacao("P01", "CONV-A", BigDecimal.TEN, semData))
                .withMessageContaining("dataDesconto");
    }
}
