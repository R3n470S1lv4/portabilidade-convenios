package br.com.portabilidade.infra.processamento;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("portabilidade.processador")
public record ProcessadorProperties(int threads, int lote, Duration prazoDeEncerramento) {
}
