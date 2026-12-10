package br.com.portabilidade.config;

import br.com.portabilidade.dominio.agenda.PoliticaElegibilidade;
import br.com.portabilidade.dominio.operacao.PoliticaAcompanhamento;
import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Cria os objetos do domínio, que não conhece o Spring. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(AcompanhamentoProperties.class)
public class DominioConfig {

    @Bean
    PoliticaElegibilidade politicaElegibilidade(Clock relogio) {
        return new PoliticaElegibilidade(relogio);
    }

    @Bean
    PoliticaAcompanhamento politicaAcompanhamento(AcompanhamentoProperties propriedades) {
        return propriedades.paraPolitica();
    }
}
