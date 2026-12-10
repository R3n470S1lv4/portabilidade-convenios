package br.com.portabilidade.dominio.operacao;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MotivoRejeicaoTest {

    @Test
    void guardaOTextoInformado() {
        assertThat(MotivoRejeicao.informado("Parcela já liquidada").texto()).contains("Parcela já liquidada");
    }

    @Test
    void naoInformadoNaoTemTexto() {
        assertThat(MotivoRejeicao.naoInformado().texto()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "\u0000\n\t"})
    void textoSemConteudoEquivaleANaoInformado(String vazio) {
        assertThat(MotivoRejeicao.informado(vazio)).isEqualTo(MotivoRejeicao.naoInformado());
    }

    // O caractere U+202E inverte a ordem de exibição do texto seguinte.
    @Test
    void removeCaracteresDeControle() {
        String comControle = "Saldo\u0000 \u001B[31minsu\u0085fi\u202Eciente";

        assertThat(MotivoRejeicao.informado(comControle).texto()).contains("Saldo [31minsuficiente");
    }

    @Test
    void limitaOTamanho() {
        assertThat(MotivoRejeicao.informado("a".repeat(300)).texto()).contains("a".repeat(300));
        assertThat(MotivoRejeicao.informado("a".repeat(301)).texto()).contains("a".repeat(300));
    }

    @Test
    void limiteNaoParteUmCaractereAoMeio() {
        String emojiNoLimite = "a".repeat(299) + "😀";

        assertThat(MotivoRejeicao.informado(emojiNoLimite).texto()).contains("a".repeat(299));
    }
}
