package br.com.portabilidade.aplicacao;

import static br.com.portabilidade.dominio.operacao.SituacaoAcompanhamento.FALHA_INTEGRACAO;
import static br.com.portabilidade.dominio.operacao.SituacaoAcompanhamento.NOVA_TENTATIVA;
import static br.com.portabilidade.dominio.operacao.TipoFalha.RECUSA_TECNICA;
import static br.com.portabilidade.dominio.operacao.TipoFalha.TIMEOUT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.portabilidade.PortabilidadeApplication;
import br.com.portabilidade.RelogioDeTeste;
import br.com.portabilidade.aplicacao.porta.CentralConvenios;
import br.com.portabilidade.aplicacao.porta.FilaDeOperacoes;
import br.com.portabilidade.aplicacao.porta.Operacoes;
import br.com.portabilidade.aplicacao.porta.ResultadoConsulta.Confirmada;
import br.com.portabilidade.aplicacao.porta.ResultadoRegistro;
import br.com.portabilidade.aplicacao.porta.ResultadoRegistro.Aceito;
import br.com.portabilidade.aplicacao.porta.ResumoDaOperacao;
import br.com.portabilidade.aplicacao.porta.VersaoDaOperacao;
import br.com.portabilidade.config.ChaveDeTeste;
import br.com.portabilidade.dominio.operacao.StatusOperacao;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** CA-04.6 e CA-06.7: a aplicação é encerrada e iniciada de novo sobre o mesmo arquivo de banco. */
class RetomadaAposReinicioTest {

    private static final Instant INICIO = Instant.parse("2030-01-10T15:00:00Z");
    private static final UUID CHAVE = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final String PROTOCOLO = "PROT-1";

    @TempDir
    private Path pasta;

    @Test
    void operacaoComProtocoloSoEhConsultada() {
        try (ConfigurableApplicationContext primeiraExecucao = iniciar()) {
            when(central(primeiraExecucao).registrar(any())).thenReturn(new Aceito(PROTOCOLO));
            criarEProcessar(primeiraExecucao);
        }

        try (ConfigurableApplicationContext segundaExecucao = iniciar()) {
            when(central(segundaExecucao).consultar(PROTOCOLO)).thenReturn(new Confirmada());
            processarDepoisDeUmMinuto(segundaExecucao);

            verify(central(segundaExecucao)).consultar(PROTOCOLO);
            verify(central(segundaExecucao), never()).registrar(any());
            assertThat(lerStatus(segundaExecucao)).isEqualTo(StatusOperacao.CONFIRMADA);
        }
    }

    @Test
    void operacaoSemProtocoloEhReenviadaComAMesmaChave() {
        try (ConfigurableApplicationContext primeiraExecucao = iniciar()) {
            when(central(primeiraExecucao).registrar(any()))
                    .thenReturn(new ResultadoRegistro.Falha(TIMEOUT, "detalhe de teste"));
            criarEProcessar(primeiraExecucao);
        }

        try (ConfigurableApplicationContext segundaExecucao = iniciar()) {
            when(central(segundaExecucao).registrar(any())).thenReturn(new Aceito(PROTOCOLO));
            processarDepoisDeUmMinuto(segundaExecucao);

            verify(central(segundaExecucao)).registrar(argThat(pedido -> pedido.chaveIdempotencia().equals(CHAVE)));
        }
    }

    @Test
    void falhaDeIntegracaoContinuaSinalizadaEAceitaNovaTentativa() {
        UUID id;
        try (ConfigurableApplicationContext primeiraExecucao = iniciar()) {
            when(central(primeiraExecucao).registrar(any()))
                    .thenReturn(new ResultadoRegistro.Falha(RECUSA_TECNICA, "detalhe de teste"));
            criarEProcessar(primeiraExecucao);
            id = obterUnicaDoPainel(primeiraExecucao).id();
        }

        try (ConfigurableApplicationContext segundaExecucao = iniciar()) {
            assertThat(obterUnicaDoPainel(segundaExecucao).situacaoAcompanhamento()).isEqualTo(FALHA_INTEGRACAO);
            segundaExecucao.getBean(TentarOperacaoNovamente.class).marcarNovaTentativa(id);
        }

        try (ConfigurableApplicationContext terceiraExecucao = iniciar()) {
            assertThat(obterUnicaDoPainel(terceiraExecucao).situacaoAcompanhamento()).isEqualTo(NOVA_TENTATIVA);
            when(central(terceiraExecucao).registrar(any())).thenReturn(new Aceito(PROTOCOLO));
            processarProntas(terceiraExecucao);

            verify(central(terceiraExecucao)).registrar(argThat(pedido -> pedido.chaveIdempotencia().equals(CHAVE)));
        }
    }

    private static ResumoDaOperacao obterUnicaDoPainel(ConfigurableApplicationContext aplicacao) {
        List<ResumoDaOperacao> resumos = aplicacao.getBean(ConsultarOperacoes.class).listar();
        assertThat(resumos).hasSize(1);
        return resumos.get(0);
    }

    private static void criarEProcessar(ConfigurableApplicationContext aplicacao) {
        aplicacao.getBean(Operacoes.class).registrar(OperacaoDeTeste.nova(CHAVE, INICIO, "P01"));
        processarProntas(aplicacao);
    }

    private static void processarDepoisDeUmMinuto(ConfigurableApplicationContext aplicacao) {
        aplicacao.getBean(RelogioDeTeste.class).avancar(Duration.ofMinutes(1));
        processarProntas(aplicacao);
    }

    private static void processarProntas(ConfigurableApplicationContext aplicacao) {
        Instant agora = aplicacao.getBean(RelogioDeTeste.class).instant();
        for (VersaoDaOperacao pronta : aplicacao.getBean(FilaDeOperacoes.class).buscarProntas(agora, 10)) {
            aplicacao.getBean(ProcessarOperacao.class).processar(pronta);
        }
    }

    private static StatusOperacao lerStatus(ConfigurableApplicationContext aplicacao) {
        return aplicacao.getBean(Operacoes.class).buscarPelaChave(CHAVE).orElseThrow()
                .operacao().situacao().status();
    }

    private static CentralConvenios central(ConfigurableApplicationContext aplicacao) {
        return aplicacao.getBean(CentralConvenios.class);
    }

    private ConfigurableApplicationContext iniciar() {
        return new SpringApplicationBuilder(PortabilidadeApplication.class, Substitutos.class)
                .initializers(new ChaveDeTeste())
                .run("--server.port=0",
                        "--spring.datasource.url=jdbc:h2:file:" + pasta.resolve("portabilidade"));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Substitutos {

        @Bean
        @Primary
        CentralConvenios centralDeTeste() {
            return mock(CentralConvenios.class);
        }

        @Bean
        @Primary
        RelogioDeTeste relogioDeTeste() {
            return new RelogioDeTeste(INICIO);
        }
    }
}
