package br.com.centralsimulada.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration(proxyBeanMethods = false)
public class ChaveAssinaturaConfig {

    private static final String PROPRIEDADE = "CENTRAL_HMAC_SECRET";

    // Lida do Environment: com @ConfigurationProperties ou @Value, o erro do Spring imprimiria o valor.
    @Bean
    ChaveAssinatura chaveAssinatura(Environment environment) {
        try {
            return new ChaveAssinatura(environment.getProperty(PROPRIEDADE));
        } catch (IllegalArgumentException e) {
            // Sem a causa: a exceção de placeholder do Spring traz o valor da chave na mensagem.
            throw new IllegalStateException(PROPRIEDADE + " ausente ou inválida: defina uma chave com pelo menos "
                    + "32 caracteres. Rode scripts/gerar-chave.sh na raiz do projeto para criar o .env.");
        }
    }
}
