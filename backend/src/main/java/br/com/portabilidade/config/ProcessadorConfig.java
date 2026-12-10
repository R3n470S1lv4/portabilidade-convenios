package br.com.portabilidade.config;

import br.com.portabilidade.aplicacao.ParametrosDoProcessamento;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Vale mesmo com o agendador desligado: o caso de uso também usa os parâmetros. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(ProcessadorProperties.class)
public class ProcessadorConfig {

    @Bean
    ParametrosDoProcessamento parametrosDoProcessamento(ProcessadorProperties propriedades) {
        return propriedades.paraParametros();
    }
}
