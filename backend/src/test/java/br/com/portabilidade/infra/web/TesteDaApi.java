package br.com.portabilidade.infra.web;

import br.com.portabilidade.RelogioDeTeste;
import br.com.portabilidade.aplicacao.porta.CentralConvenios;
import br.com.portabilidade.config.ChaveDeTeste;
import br.com.portabilidade.infra.persistencia.BancoDeTeste;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Base dos testes da API: aplicação completa, com a Central simulada, o relógio do teste e o banco vazio. */
@SpringBootTest
@AutoConfigureMockMvc
@ContextConfiguration(initializers = ChaveDeTeste.class)
@Import(TesteDaApi.RelogioControlado.class)
abstract class TesteDaApi {

    /** Em Brasília ainda são 23:30 do dia 9. */
    static final Instant AGORA = Instant.parse("2030-01-10T02:30:00Z");

    @MockitoBean
    CentralConvenios central;

    @Autowired
    RelogioDeTeste relogio;

    @Autowired
    private MockMvcTester api;

    BancoDeTeste banco;

    @BeforeEach
    void prepararBancoERelogio(@Autowired JdbcTemplate jdbc) {
        relogio.ajustarPara(AGORA);
        banco = new BancoDeTeste(jdbc);
        banco.limpar();
    }

    MvcTestResult registrarAutorizacao(String beneficiarioId, String convenioId) {
        return registrarAutorizacao("""
                {"beneficiarioId": "%s", "convenioId": "%s"}
                """.formatted(beneficiarioId, convenioId));
    }

    MvcTestResult registrarAutorizacao(String corpo) {
        return api.post().uri("/api/autorizacoes").contentType(MediaType.APPLICATION_JSON).content(corpo).exchange();
    }

    MvcTestResult registrarAutorizacaoEmTextoPuro(String corpo) {
        return api.post().uri("/api/autorizacoes").contentType(MediaType.TEXT_PLAIN).content(corpo).exchange();
    }

    MvcTestResult criarOperacao(String chaveIdempotencia, String corpo) {
        return api.post().uri("/api/operacoes").header("Idempotency-Key", chaveIdempotencia)
                .contentType(MediaType.APPLICATION_JSON).content(corpo).exchange();
    }

    MvcTestResult criarOperacaoSemChave(String corpo) {
        return api.post().uri("/api/operacoes").contentType(MediaType.APPLICATION_JSON).content(corpo).exchange();
    }

    MvcTestResult listarOperacoes() {
        return consultar("/api/operacoes");
    }

    MvcTestResult consultarOperacao(String id) {
        return consultar("/api/operacoes/" + id);
    }

    MvcTestResult tentarNovamente(String id) {
        return api.post().uri("/api/operacoes/{id}/tentativas", id)
                .contentType(MediaType.APPLICATION_JSON).content("{}").exchange();
    }

    MvcTestResult tentarNovamenteComTipo(String id, MediaType tipoDoConteudo) {
        return api.post().uri("/api/operacoes/{id}/tentativas", id)
                .contentType(tipoDoConteudo).content("{}").exchange();
    }

    MvcTestResult tentarNovamenteSemCorpo(String id) {
        return api.post().uri("/api/operacoes/{id}/tentativas", id).exchange();
    }

    MvcTestResult enviar(HttpMethod metodo, String caminho) {
        return api.method(metodo).uri(caminho).contentType(MediaType.APPLICATION_JSON).content("{}").exchange();
    }

    MvcTestResult consultarDeOutroSite(String caminho) {
        return api.get().uri(caminho).header(HttpHeaders.ORIGIN, "https://outro-site.example").exchange();
    }

    MvcTestResult consultarAgenda(String beneficiarioId) {
        return api.get().uri("/api/beneficiarios/{id}/agenda", beneficiarioId).exchange();
    }

    MvcTestResult consultar(String caminho) {
        return api.get().uri(caminho).exchange();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class RelogioControlado {

        @Bean
        @Primary
        RelogioDeTeste relogioDeTeste() {
            return new RelogioDeTeste(AGORA);
        }
    }
}
