package br.com.portabilidade.aplicacao;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.portabilidade.PortabilidadeApplication;
import br.com.portabilidade.aplicacao.porta.Operacoes;
import br.com.portabilidade.config.ChaveDeTeste;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * A aplicação roda em outro processo, morto à força: encerrar o contexto do Spring fecharia o banco de forma
 * ordenada e gravaria o que faltasse. Não cobre a queda de energia.
 */
@Timeout(120)
class QuedaAbruptaTest {

    private static final UUID CHAVE = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final String AVISO_DE_OPERACAO_GRAVADA = "OPERACAO-GRAVADA";

    @TempDir
    private Path pasta;

    @Test
    void operacaoGravadaSobreviveAMorteDoProcesso() throws Exception {
        Process aplicacao = iniciarEmOutroProcesso();
        try {
            esperarOperacaoGravada(aplicacao);
        } finally {
            aplicacao.destroyForcibly().waitFor();
        }

        try (ConfigurableApplicationContext aplicacaoReiniciada = iniciar(pasta)) {
            assertThat(aplicacaoReiniciada.getBean(Operacoes.class).buscarPelaChave(CHAVE)).isPresent();
        }
    }

    private Process iniciarEmOutroProcesso() throws IOException {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        return new ProcessBuilder(java, "-cp", System.getProperty("java.class.path"),
                AplicacaoQueGravaEEspera.class.getName(), pasta.toString())
                .directory(pasta.toFile())
                .redirectErrorStream(true)
                .start();
    }

    private static void esperarOperacaoGravada(Process aplicacao) throws IOException {
        BufferedReader saida = aplicacao.inputReader();
        boolean gravada = saida.lines().anyMatch(AVISO_DE_OPERACAO_GRAVADA::equals);
        assertThat(gravada).as("o outro processo gravou a operação").isTrue();
    }

    /** Usa só a configuração de produção, sem a de teste, que troca o banco por um em memória. */
    private static ConfigurableApplicationContext iniciar(Path pasta) {
        return new SpringApplicationBuilder(PortabilidadeApplication.class)
                .initializers(new ChaveDeTeste())
                .run("--spring.config.location=classpath:/application.yml",
                        "--PORTABILIDADE_DADOS=" + pasta,
                        "--server.port=0",
                        "--portabilidade.processador.habilitado=false");
    }

    static class AplicacaoQueGravaEEspera {

        public static void main(String[] args) throws IOException {
            ConfigurableApplicationContext aplicacao = iniciar(Path.of(args[0]));
            aplicacao.getBean(Operacoes.class).registrar(OperacaoDeTeste.nova(CHAVE, Instant.now(), "P01"));
            System.out.println(AVISO_DE_OPERACAO_GRAVADA);
            // Espera ser morta. Se o teste terminar antes, a entrada se fecha e este processo também termina.
            System.in.read();
            aplicacao.close();
        }
    }
}
