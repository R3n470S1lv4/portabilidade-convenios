package br.com.portabilidade.infra.central;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.portabilidade.config.ChaveAssinatura;
import br.com.portabilidade.config.ChaveDeTeste;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AssinadorTest {

    private final Assinador assinador = new Assinador(new ChaveAssinatura(ChaveDeTeste.aleatoria(64)));

    @Test
    void assinaEmHexadecimalMinusculo() {
        assertThat(assinador.assinar("texto")).matches("[0-9a-f]{64}");
    }

    @Test
    void confereSomenteOTextoAssinado() {
        String assinatura = assinador.assinar("texto");

        assertThat(assinador.confere("texto", assinatura)).isTrue();
        assertThat(assinador.confere("texto adulterado", assinatura)).isFalse();
    }

    @Test
    void naoConfereAssinaturaDeOutraChave() {
        Assinador outro = new Assinador(new ChaveAssinatura(ChaveDeTeste.aleatoria(64)));

        assertThat(assinador.confere("texto", outro.assinar("texto"))).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "não é hexadecimal"})
    void naoConfereAssinaturaMalformada(String assinatura) {
        assertThat(assinador.confere("texto", assinatura)).isFalse();
    }
}
