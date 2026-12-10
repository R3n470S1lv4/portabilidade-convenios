package br.com.centralsimulada.config;

import java.util.Random;
import java.util.random.RandomGenerator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class SorteioConfig {

    // Random pode ser usado por várias requisições ao mesmo tempo; nem todo RandomGenerator pode.
    @Bean
    RandomGenerator sorteio() {
        return new Random();
    }
}
