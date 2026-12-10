package br.com.portabilidade.dominio.operacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PoliticaAcompanhamentoTest {

    private static final Duration UM_SEGUNDO = Duration.ofSeconds(1);
    private static final Duration DOIS_SEGUNDOS = Duration.ofSeconds(2);

    private final PoliticaAcompanhamento politica = PoliticaAcompanhamento.padrao();

    @ParameterizedTest
    @CsvSource({"1, 1", "2, 2", "3, 4", "4, 8"})
    void esperaAposFalhaDobra(int falhas, int segundos) {
        assertThat(politica.calcularEsperaAposFalha(falhas)).hasSeconds(segundos);
    }

    @ParameterizedTest
    @CsvSource({"1, 2", "2, 4", "3, 8", "4, 16", "5, 30", "6, 30", "100000, 30"})
    void esperaAposPendenteDobraAteOMaximo(int consultas, int segundos) {
        assertThat(politica.calcularEsperaAposPendente(consultas)).hasSeconds(segundos);
    }

    @ParameterizedTest
    @CsvSource({"4, false", "5, true"})
    void oLimiteEhDeCincoFalhas(int falhas, boolean atingiu) {
        assertThat(politica.atingiuLimiteDeFalhas(falhas)).isEqualTo(atingiu);
    }

    @ParameterizedTest
    @CsvSource({"PT4M59.999999S, false", "PT5M, true", "PT6M, true"})
    void aDuracaoMaximaEhDeCincoMinutos(Duration duracao, boolean atingiu) {
        assertThat(politica.atingiuDuracaoMaxima(duracao)).isEqualTo(atingiu);
    }

    @ParameterizedTest
    @CsvSource({"59, 59", "60, 60", "61, 60", "2147483647, 60"})
    void aEsperaPedidaPelaCentralEhDeNoMaximoUmMinuto(int pedida, int limitada) {
        assertThat(politica.limitarEsperaPedida(Duration.ofSeconds(pedida))).hasSeconds(limitada);
    }

    @Test
    void valoresPodemSerAjustados() {
        PoliticaAcompanhamento ajustada = new PoliticaAcompanhamento(2, Duration.ofMillis(10), Duration.ofMillis(20),
                Duration.ofMillis(50), Duration.ofMillis(80), Duration.ofSeconds(1));

        assertThat(ajustada.atingiuLimiteDeFalhas(2)).isTrue();
        assertThat(ajustada.calcularEsperaAposFalha(2)).hasMillis(20);
        assertThat(ajustada.calcularEsperaAposPendente(3)).hasMillis(50);
        assertThat(ajustada.limitarEsperaPedida(UM_SEGUNDO)).hasMillis(80);
        assertThat(ajustada.atingiuDuracaoMaxima(UM_SEGUNDO)).isTrue();
    }

    @Test
    void limiteDeFalhasEhDeAoMenosUma() {
        assertThatExceptionOfType(PoliticaAcompanhamentoInvalidaException.class)
                .isThrownBy(() -> new PoliticaAcompanhamento(0, UM_SEGUNDO, UM_SEGUNDO, UM_SEGUNDO, UM_SEGUNDO,
                        UM_SEGUNDO))
                .withMessageContaining("limiteDeFalhas");
    }

    @Test
    void esperasEDuracaoSaoMaioresQueZero() {
        Duration ausente = null;

        validarRecusa("esperaInicialEntreFalhas", Duration.ZERO, UM_SEGUNDO, UM_SEGUNDO, UM_SEGUNDO, UM_SEGUNDO);
        validarRecusa("esperaInicialDePendente", UM_SEGUNDO, UM_SEGUNDO.negated(), UM_SEGUNDO, UM_SEGUNDO, UM_SEGUNDO);
        validarRecusa("esperaMaximaDePendente", UM_SEGUNDO, UM_SEGUNDO, ausente, UM_SEGUNDO, UM_SEGUNDO);
        validarRecusa("esperaMaximaPedida", UM_SEGUNDO, UM_SEGUNDO, UM_SEGUNDO, Duration.ZERO, UM_SEGUNDO);
        validarRecusa("duracaoMaxima", UM_SEGUNDO, UM_SEGUNDO, UM_SEGUNDO, UM_SEGUNDO, Duration.ZERO);
    }

    @Test
    void esperaMaximaDePendenteNaoEhMenorQueAInicial() {
        validarRecusa("esperaMaximaDePendente", UM_SEGUNDO, DOIS_SEGUNDOS, UM_SEGUNDO, UM_SEGUNDO, UM_SEGUNDO);
    }

    private static void validarRecusa(String campoRecusado, Duration entreFalhas, Duration inicialDePendente,
            Duration maximaDePendente, Duration maximaPedida, Duration duracaoMaxima) {
        assertThatExceptionOfType(PoliticaAcompanhamentoInvalidaException.class)
                .isThrownBy(() -> new PoliticaAcompanhamento(5, entreFalhas, inicialDePendente, maximaDePendente,
                        maximaPedida, duracaoMaxima))
                .withMessageContaining(campoRecusado);
    }
}
