package br.com.portabilidade.aplicacao;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import br.com.portabilidade.RelogioDeTeste;
import br.com.portabilidade.aplicacao.porta.CentralConvenios;
import br.com.portabilidade.aplicacao.porta.FilaDeOperacoes;
import br.com.portabilidade.aplicacao.porta.OperacaoComEventos;
import br.com.portabilidade.aplicacao.porta.Operacoes;
import br.com.portabilidade.aplicacao.porta.ResultadoRegistro.Aceito;
import br.com.portabilidade.aplicacao.porta.VersaoDaOperacao;
import br.com.portabilidade.config.ChaveDeTeste;
import br.com.portabilidade.dominio.operacao.EventoOperacao;
import br.com.portabilidade.dominio.operacao.OperacaoPortabilidade;
import br.com.portabilidade.dominio.operacao.TipoEvento;
import br.com.portabilidade.infra.persistencia.BancoDeTeste;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** Base dos testes do processamento. Sem transação por teste, porque ela esconderia corridas e o que foi desfeito. */
@SpringBootTest
@ContextConfiguration(initializers = ChaveDeTeste.class)
@Import(TesteDoProcessamento.RelogioControlado.class)
abstract class TesteDoProcessamento {

    static final Instant INICIO = Instant.parse("2030-01-10T15:00:00Z");
    static final UUID CHAVE = UUID.fromString("00000000-0000-0000-0000-000000000001");
    static final UUID OUTRA_CHAVE = UUID.fromString("00000000-0000-0000-0000-000000000002");
    static final String PROTOCOLO = "PROT-1";

    private static final int LOTE = 10;

    @MockitoBean
    CentralConvenios central;

    @Autowired
    RelogioDeTeste relogio;

    @Autowired
    Operacoes operacoes;

    @Autowired
    FilaDeOperacoes fila;

    @Autowired
    ProcessarOperacao processarOperacao;

    BancoDeTeste banco;

    @BeforeEach
    void preparar(@Autowired JdbcTemplate jdbc) {
        banco = new BancoDeTeste(jdbc);
        banco.limpar();
        relogio.ajustarPara(INICIO);
    }

    OperacaoPortabilidade criarOperacao(UUID chave, String... parcelaIds) {
        OperacaoPortabilidade nova = OperacaoDeTeste.nova(chave, relogio.instant(), parcelaIds);
        operacoes.registrar(nova);
        return nova;
    }

    /** Cria a operação e processa o registro. Deixa o relógio na hora da primeira consulta. */
    OperacaoPortabilidade criarOperacaoComProtocolo() {
        when(central.registrar(any())).thenReturn(new Aceito(PROTOCOLO));
        OperacaoPortabilidade nova = criarOperacao(CHAVE, "P01");
        processarProntas();
        avancarSegundos(2);
        return nova;
    }

    void processarProntas() {
        for (VersaoDaOperacao pronta : buscarProntas()) {
            processarOperacao.processar(pronta);
        }
    }

    List<VersaoDaOperacao> buscarProntas() {
        return fila.buscarProntas(relogio.instant(), LOTE);
    }

    VersaoDaOperacao obterUnicaPronta() {
        List<VersaoDaOperacao> prontas = buscarProntas();
        if (prontas.size() != 1) {
            throw new AssertionError("esperava uma operação pronta, e há " + prontas.size());
        }
        return prontas.get(0);
    }

    void avancarSegundos(long segundos) {
        relogio.avancar(Duration.ofSeconds(segundos));
    }

    OperacaoPortabilidade lerOperacao() {
        return lerComEventos(CHAVE).operacao();
    }

    List<EventoOperacao> lerEventos() {
        return lerComEventos(CHAVE).eventos();
    }

    List<TipoEvento> lerTiposDosEventos() {
        return lerEventos().stream().map(EventoOperacao::tipo).toList();
    }

    private OperacaoComEventos lerComEventos(UUID chave) {
        return operacoes.buscarPelaChave(chave).orElseThrow();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class RelogioControlado {

        @Bean
        @Primary
        RelogioDeTeste relogioDeTeste() {
            return new RelogioDeTeste(INICIO);
        }
    }
}
