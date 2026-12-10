package br.com.centralsimulada;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.centralsimulada.config.ChaveDeTeste;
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
}
