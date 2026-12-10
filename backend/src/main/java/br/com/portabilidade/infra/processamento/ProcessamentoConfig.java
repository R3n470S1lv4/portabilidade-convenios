package br.com.portabilidade.infra.processamento;

import br.com.portabilidade.aplicacao.ProcessarOperacao;
import br.com.portabilidade.aplicacao.porta.FilaDeOperacoes;
import java.time.Clock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "portabilidade.processador.habilitado", havingValue = "true")
@EnableScheduling
@EnableConfigurationProperties(ProcessadorProperties.class)
public class ProcessamentoConfig {

    @Bean
    AgendadorDeOperacoes agendadorDeOperacoes(FilaDeOperacoes fila, ProcessarOperacao processarOperacao,
            Clock relogio, ProcessadorProperties propriedades) {
        return new AgendadorDeOperacoes(fila, processarOperacao, relogio, propriedades);
    }
}
