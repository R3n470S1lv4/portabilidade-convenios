package br.com.centralsimulada;

import br.com.centralsimulada.assinatura.Assinador;
import br.com.centralsimulada.config.ChaveDeTeste;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ContextConfiguration;

/** Base dos testes que sobem a Central e a chamam por HTTP, com relógio, espera e sorteio controlados. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ContextConfiguration(initializers = ChaveDeTeste.class)
@Import(TesteDeApi.Configuracao.class)
public abstract class TesteDeApi {

    @Autowired
    protected RelogioDeTeste relogio;

    @Autowired
    protected EsperaDeTeste espera;

    @Autowired
    protected SorteioDeTeste sorteio;

    protected ClienteDaCentral central;

    @Autowired
    private Assinador assinador;

    @LocalServerPort
    private int porta;

    @BeforeEach
    void criarCliente() {
        central = new ClienteDaCentral(porta, assinador, relogio);
    }

    // O contexto é compartilhado entre as classes de teste.
    @BeforeEach
    void reiniciarControles() {
        espera.reiniciar();
        sorteio.reiniciar();
    }

    @TestConfiguration
    static class Configuracao {

        @Bean
        @Primary
        RelogioDeTeste relogioDeTeste() {
            return new RelogioDeTeste();
        }

        @Bean
        @Primary
        EsperaDeTeste esperaDeTeste() {
            return new EsperaDeTeste();
        }

        @Bean
        @Primary
        SorteioDeTeste sorteioDeTeste() {
            return new SorteioDeTeste();
        }
    }
}
