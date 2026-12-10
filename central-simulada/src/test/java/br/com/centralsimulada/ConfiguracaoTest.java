package br.com.centralsimulada;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.centralsimulada.config.ChaveDeTeste;
import br.com.centralsimulada.config.SimuladorProperties;
import br.com.centralsimulada.config.SimuladorProperties.Falhas;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ContextConfiguration;

@SpringBootTest
@ContextConfiguration(initializers = ChaveDeTeste.class)
class ConfiguracaoTest {

    @Autowired
    private Environment environment;

    @Autowired
    private SimuladorProperties simulador;

    @ParameterizedTest
    @CsvSource({
        "server.address, 127.0.0.1",
        "server.port, 8081",
        "spring.web.error.include-stacktrace, never",
        "spring.web.error.include-message, never",
        "spring.web.error.include-exception, false"
    })
    void usaConfiguracaoSegura(String propriedade, String esperado) {
        assertThat(environment.getProperty(propriedade)).isEqualTo(esperado);
    }

    @Test
    void falhasDoModoPadraoSeguemOsValoresDefinidos() {
        Duration oitoSegundos = Duration.ofSeconds(8);
        double indisponibilidade = 0.10;
        double atraso = 0.10;
        double rejeicao = 0.20;
        Falhas falhas = new Falhas(indisponibilidade, atraso, rejeicao);

        assertThat(simulador).isEqualTo(new SimuladorProperties(oitoSegundos, oitoSegundos, falhas));
    }
}
