package br.com.portabilidade.infra.persistencia;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.portabilidade.PortabilidadeApplication;
import br.com.portabilidade.aplicacao.porta.Autorizacoes;
import br.com.portabilidade.config.ChaveDeTeste;
import br.com.portabilidade.dominio.autorizacao.Autorizacao;
import java.nio.file.Path;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

class BancoEmArquivoTest {

    @TempDir
    private Path pasta;

    @Test
    void autorizacaoContinuaGravadaDepoisDeReiniciarAAplicacao() {
        Autorizacao autorizacao =
                new Autorizacao("AUT-1", "BENEF-001", "CONV-A", Instant.parse("2030-01-10T15:00:00Z"));

        try (ConfigurableApplicationContext primeiraExecucao = iniciar()) {
            primeiraExecucao.getBean(Autorizacoes.class).registrar(autorizacao);
        }

        try (ConfigurableApplicationContext segundaExecucao = iniciar()) {
            assertThat(segundaExecucao.getBean(Autorizacoes.class).buscar("BENEF-001", "CONV-A"))
                    .contains(autorizacao);
        }
    }

    private ConfigurableApplicationContext iniciar() {
        return new SpringApplicationBuilder(PortabilidadeApplication.class)
                .initializers(new ChaveDeTeste())
                .run("--server.port=0",
                        "--spring.datasource.url=jdbc:h2:file:" + pasta.resolve("portabilidade"));
    }
}
