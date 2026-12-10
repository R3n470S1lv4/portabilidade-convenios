package br.com.portabilidade.config;

import br.com.portabilidade.dominio.agenda.PoliticaElegibilidade;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Cria os objetos do domínio, que não conhece o Spring. */
@Configuration(proxyBeanMethods = false)
public class DominioConfig {

    @Bean
    PoliticaElegibilidade politicaElegibilidade(Clock relogio) {
        return new PoliticaElegibilidade(relogio);
    }
}
