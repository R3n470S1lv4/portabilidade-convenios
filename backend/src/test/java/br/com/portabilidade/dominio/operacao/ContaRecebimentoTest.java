package br.com.portabilidade.dominio.operacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ContaRecebimentoTest {

    @Test
    void toStringNaoRevelaAConta() {
        assertThat(new ContaRecebimento("001", "0042", "98765-4")).hasToString("ContaRecebimento[***]");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    void recusaContaIncompleta(String ausente) {
        assertThatIllegalArgumentException().isThrownBy(() -> new ContaRecebimento(ausente, "0042", "98765-4"));
        assertThatIllegalArgumentException().isThrownBy(() -> new ContaRecebimento("001", ausente, "98765-4"));
        assertThatIllegalArgumentException().isThrownBy(() -> new ContaRecebimento("001", "0042", ausente));
    }
}
