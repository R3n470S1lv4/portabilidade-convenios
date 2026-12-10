package br.com.portabilidade;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.portabilidade.config.ChaveDeTeste;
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
        "server.port, 8080",
        "spring.web.error.include-stacktrace, never",
        "spring.web.error.include-message, never",
        "spring.web.error.include-exception, false",
        "spring.jpa.hibernate.ddl-auto, validate",
        "spring.jpa.open-in-view, false",
        "spring.jpa.show-sql, false",
        "spring.h2.console.enabled, false",
        "portabilidade.central.url, http://127.0.0.1:8081",
        "portabilidade.central.timeout-conexao, 2s",
        "portabilidade.central.timeout-resposta, 5s"
    })
    void usaConfiguracaoSegura(String propriedade, String esperado) {
        assertThat(environment.getProperty(propriedade)).isEqualTo(esperado);
    }
}
