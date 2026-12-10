package br.com.portabilidade.infra.processamento;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.portabilidade.PortabilidadeApplication;
import br.com.portabilidade.aplicacao.OperacaoDeTeste;
import br.com.portabilidade.aplicacao.porta.CentralConvenios;
import br.com.portabilidade.aplicacao.porta.Operacoes;
import br.com.portabilidade.aplicacao.porta.ResultadoRegistro.Aceito;
import br.com.portabilidade.config.ChaveDeTeste;
import java.time.Instant;
import java.util.UUID;
import org.apache.commons.lang3.ArrayUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

class ProcessamentoConfigTest {

    private static final int LIMITE_EM_MILISSEGUNDOS = 10_000;

    @Test
    void habilitadoEnviaSozinhoAsOperacoesProntas() {
        try (ConfigurableApplicationContext aplicacao = iniciar(
                "--portabilidade.processador.habilitado=true", "--portabilidade.processador.intervalo=10ms")) {
            CentralConvenios central = aplicacao.getBean(CentralConvenios.class);

            aplicacao.getBean(Operacoes.class)
                    .registrar(OperacaoDeTeste.nova(UUID.randomUUID(), Instant.now(), "P01"));

            verify(central, timeout(LIMITE_EM_MILISSEGUNDOS)).registrar(any());
        }
    }

    @Test
    void desabilitadoNaoCriaOAgendador() {
        try (ConfigurableApplicationContext aplicacao = iniciar("--portabilidade.processador.habilitado=false")) {
            assertThat(aplicacao.getBeansOfType(AgendadorDeOperacoes.class)).isEmpty();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"threads=0", "lote=0", "lote=-1", "intervalo=0s", "duracao-da-tomada=0s",
        "duracao-da-tomada=-1s", "prazo-de-encerramento=0s"})
    void naoSobeComParametroQueNaoSejaMaiorQueZero(String parametro) {
        Throwable erro = catchThrowable(() -> iniciar("--portabilidade.processador." + parametro).close());

        assertThat(erro).rootCause().hasMessageContaining("deve ser maior que zero");
    }

    private static ConfigurableApplicationContext iniciar(String... opcoes) {
        return new SpringApplicationBuilder(PortabilidadeApplication.class, CentralSubstituta.class)
                .initializers(new ChaveDeTeste())
                .run(ArrayUtils.add(opcoes, "--server.port=0"));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class CentralSubstituta {

        @Bean
        @Primary
        CentralConvenios centralDeTeste() {
            CentralConvenios central = mock(CentralConvenios.class);
            when(central.registrar(any())).thenReturn(new Aceito("PROT-1"));
            return central;
        }
    }
}
