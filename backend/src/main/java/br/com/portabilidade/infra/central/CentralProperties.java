package br.com.portabilidade.infra.central;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("portabilidade.central")
public record CentralProperties(URI url, Duration timeoutConexao, Duration timeoutResposta) {
}
