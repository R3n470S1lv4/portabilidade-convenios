package br.com.portabilidade.config;

import br.com.portabilidade.aplicacao.ParametrosDoProcessamento;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("portabilidade.processador")
record ProcessadorProperties(Duration intervalo, int threads, int lote, Duration duracaoDaTomada,
        Duration prazoDeEncerramento) {

    ParametrosDoProcessamento paraParametros() {
        return new ParametrosDoProcessamento(intervalo, threads, lote, duracaoDaTomada, prazoDeEncerramento);
    }
}
