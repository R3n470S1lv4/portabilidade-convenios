package br.com.centralsimulada.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ChaveAssinaturaTest {

    @Test
    void aceitaChaveComTamanhoMinimo() {
        String valor = ChaveDeTeste.aleatoria(32);

        assertThat(new ChaveAssinatura(valor).bytes()).isEqualTo(valor.getBytes(StandardCharsets.UTF_8));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "                                        "})
    void recusaChaveAusenteOuVazia(String valor) {
        assertThatIllegalArgumentException().isThrownBy(() -> new ChaveAssinatura(valor));
    }

    @Test
    void recusaChaveCurtaSemRevelarOValor() {
        String curta = ChaveDeTeste.aleatoria(31);

        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ChaveAssinatura(curta))
                .withMessageNotContaining(curta);
    }

    @Test
    void toStringNaoRevelaOValor() {
        String valor = ChaveDeTeste.aleatoria(64);

        assertThat(new ChaveAssinatura(valor)).asString().doesNotContain(valor).isEqualTo("ChaveAssinatura[***]");
    }
}
