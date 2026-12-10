package br.com.centralsimulada;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import br.com.centralsimulada.config.ChaveAssinatura;
import br.com.centralsimulada.config.ChaveDeTeste;
import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;
import org.assertj.core.util.Throwables;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;

@ExtendWith(OutputCaptureExtension.class)
class InicializacaoTest {

    @Test
    void sobeComChaveValida() {
        String chave = ChaveDeTeste.aleatoria(32);

        try (ConfigurableApplicationContext contexto = iniciar("--CENTRAL_HMAC_SECRET=" + chave)) {
            assertThat(contexto.getBean(ChaveAssinatura.class).bytes())
                    .isEqualTo(chave.getBytes(StandardCharsets.UTF_8));
        }
    }

    @Test
    void naoSobeSemChave(CapturedOutput saida) {
        assertThat(erroAoIniciar()).rootCause().hasMessageContaining("scripts/gerar-chave.sh");
        assertThat(saida).contains("CENTRAL_HMAC_SECRET").contains("scripts/gerar-chave.sh");
    }

    @Test
    void naoSobeComChaveVazia() {
        assertThat(erroAoIniciar("--CENTRAL_HMAC_SECRET=")).rootCause().hasMessageContaining("scripts/gerar-chave.sh");
    }

    @Test
    void naoSobeComChaveCurtaNemRevelaOValor(CapturedOutput saida) {
        String curta = ChaveDeTeste.aleatoria(31);

        Throwable erro = erroAoIniciar("--CENTRAL_HMAC_SECRET=" + curta);

        assertThat(erro).rootCause().hasMessageContaining("32 caracteres");
        assertThat(Throwables.getStackTrace(erro)).doesNotContain(curta);
        assertThat(saida).doesNotContain(curta);
    }

    // O Spring inclui o valor na exceção quando a chave contém algo como ${x} sem correspondência.
    @Test
    void naoRevelaChaveQueContemPlaceholder(CapturedOutput saida) {
        String trecho = ChaveDeTeste.aleatoria(32);

        Throwable erro = erroAoIniciar("--CENTRAL_HMAC_SECRET=" + trecho + "${inexistente}");

        assertThat(erro).rootCause().hasMessageContaining("scripts/gerar-chave.sh");
        assertThat(Throwables.getStackTrace(erro)).doesNotContain(trecho);
        assertThat(saida).doesNotContain(trecho);
    }

    private static Throwable erroAoIniciar(String... argumentos) {
        return catchThrowable(() -> iniciar(argumentos).close());
    }

    private static ConfigurableApplicationContext iniciar(String... argumentos) {
        return new SpringApplicationBuilder(CentralSimuladaApplication.class)
                .run(Stream.concat(Stream.of("--server.port=0"), Stream.of(argumentos)).toArray(String[]::new));
    }
}
