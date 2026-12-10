package br.com.centralsimulada.config;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNoException;

import br.com.centralsimulada.config.SimuladorProperties.Falhas;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SimuladorPropertiesTest {

    @ParameterizedTest
    @CsvSource({"0, 0, 0", "1, 0, 1", "0, 1, 0", "0.5, 0.5, 0.5"})
    void aceitaProbabilidadesValidas(double indisponibilidade, double atraso, double rejeicao) {
        assertThatNoException().isThrownBy(() -> new Falhas(indisponibilidade, atraso, rejeicao));
    }

    // Indisponibilidade e atraso são alternativas do mesmo sorteio: juntos, não podem passar de 1.
    @ParameterizedTest
    @CsvSource({"-0.1, 0, 0", "0, -0.1, 0", "0, 0, -0.1", "1.1, 0, 0", "0, 1.1, 0", "0, 0, 1.1", "0.6, 0.6, 0",
        "NaN, 0, 0"})
    void recusaProbabilidadesInvalidas(double indisponibilidade, double atraso, double rejeicao) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new Falhas(indisponibilidade, atraso, rejeicao))
                .withMessageContaining("simulador.falhas");
    }
}
