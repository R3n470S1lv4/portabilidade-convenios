package br.com.portabilidade.config;

import br.com.portabilidade.dominio.operacao.PoliticaAcompanhamento;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("portabilidade.acompanhamento")
record AcompanhamentoProperties(int limiteDeFalhas, Duration esperaInicialEntreFalhas,
        Duration esperaInicialDePendente, Duration esperaMaximaDePendente, Duration esperaMaximaPedida,
        Duration duracaoMaxima) {

    PoliticaAcompanhamento paraPolitica() {
        return new PoliticaAcompanhamento(limiteDeFalhas, esperaInicialEntreFalhas, esperaInicialDePendente,
                esperaMaximaDePendente, esperaMaximaPedida, duracaoMaxima);
    }
}
