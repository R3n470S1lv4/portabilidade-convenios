package br.com.portabilidade.dominio.autorizacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class AutorizacaoTest {

    private static final Instant AGORA = Instant.parse("2030-01-10T15:00:00Z");

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    void recusaCampoAusente(String ausente) {
        assertThatExceptionOfType(AutorizacaoInvalidaException.class)
                .isThrownBy(() -> new Autorizacao(ausente, "BENEF-001", "CONV-A", AGORA));
        assertThatExceptionOfType(AutorizacaoInvalidaException.class)
                .isThrownBy(() -> new Autorizacao("AUT-1", ausente, "CONV-A", AGORA));
        assertThatExceptionOfType(AutorizacaoInvalidaException.class)
                .isThrownBy(() -> new Autorizacao("AUT-1", "BENEF-001", ausente, AGORA));
    }

    @Test
    void recusaDataAusente() {
        Instant semData = null;

        assertThatExceptionOfType(AutorizacaoInvalidaException.class)
                .isThrownBy(() -> new Autorizacao("AUT-1", "BENEF-001", "CONV-A", semData));
    }

    @Test
    void guardaADataComPrecisaoDeMicrossegundos() {
        Instant comNanos = Instant.parse("2030-01-10T15:00:00.123456789Z");

        Autorizacao autorizacao = new Autorizacao("AUT-1", "BENEF-001", "CONV-A", comNanos);

        assertThat(autorizacao.registradaEm()).isEqualTo(Instant.parse("2030-01-10T15:00:00.123456Z"));
    }
}
