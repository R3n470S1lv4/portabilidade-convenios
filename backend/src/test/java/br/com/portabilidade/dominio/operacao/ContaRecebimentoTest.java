package br.com.portabilidade.dominio.operacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ContaRecebimentoTest {

    @Test
    void toStringNaoRevelaAConta() {
        assertThat(new ContaRecebimento("001", "0042", "98765-4")).hasToString("ContaRecebimento[***]");
    }

    @ParameterizedTest
    @CsvSource({"12345-6, ****-6", "123, ****23", "12, ****", "1, ****"})
    void contaMascaradaMostraSoOsDoisUltimosCaracteres(String conta, String mascarada) {
        assertThat(new ContaRecebimento("001", "0042", conta).contaMascarada()).isEqualTo(mascarada);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    void recusaContaIncompleta(String ausente) {
        assertThatExceptionOfType(ContaRecebimentoInvalidaException.class)
                .isThrownBy(() -> new ContaRecebimento(ausente, "0042", "98765-4"));
        assertThatExceptionOfType(ContaRecebimentoInvalidaException.class)
                .isThrownBy(() -> new ContaRecebimento("001", ausente, "98765-4"));
        assertThatExceptionOfType(ContaRecebimentoInvalidaException.class)
                .isThrownBy(() -> new ContaRecebimento("001", "0042", ausente));
    }
}
