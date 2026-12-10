package br.com.portabilidade.infra.central;

import br.com.portabilidade.aplicacao.porta.CentralConvenios;
import br.com.portabilidade.config.ChaveAssinatura;
import java.net.http.HttpClient;
import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(CentralProperties.class)
public class CentralConfig {

    @Bean
    CentralConvenios centralConvenios(
            CentralProperties propriedades, ChaveAssinatura chave, Clock relogio, JsonMapper json) {
        return montar(propriedades, conexao(propriedades), chave, relogio, json);
    }

    static CentralConvenios montar(CentralProperties propriedades, ClientHttpRequestFactory conexao,
            ChaveAssinatura chave, Clock relogio, JsonMapper json) {
        RestClient http = RestClient.builder().requestFactory(conexao).build();
        AssinaturaHttp assinatura = new AssinaturaHttp(new Assinador(chave), relogio);
        ClienteCentral cliente = new ClienteCentral(http, assinatura, propriedades.timeoutResposta());
        return new CentralConveniosHttp(cliente, propriedades.url(), json);
    }

    private static ClientHttpRequestFactory conexao(CentralProperties propriedades) {
        HttpClient http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .followRedirects(HttpClient.Redirect.NEVER)
                .connectTimeout(propriedades.timeoutConexao())
                .build();
        JdkClientHttpRequestFactory conexao = new JdkClientHttpRequestFactory(http);
        conexao.setReadTimeout(propriedades.timeoutResposta());
        // A assinatura cobre os bytes transmitidos: descompactar a resposta mudaria o que se confere.
        conexao.enableCompression(false);
        return conexao;
    }
}
