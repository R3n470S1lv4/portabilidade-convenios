package br.com.centralsimulada.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("simulador")
public record SimuladorProperties(@DefaultValue("8s") Duration atrasoDecisao) {
}
