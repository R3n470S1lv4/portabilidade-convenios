package br.com.portabilidade.infra.central;

import static br.com.portabilidade.dominio.operacao.TipoFalha.RESPOSTA_INESPERADA;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.portabilidade.aplicacao.porta.ResultadoConsulta;
import br.com.portabilidade.aplicacao.porta.ResultadoRegistro;
import java.time.Duration;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Uma resposta sem assinatura válida nunca decide a operação. */
class RespostaAssinadaTest extends TesteDaCentral {

    private static final String CONFIRMADA = "{\"status\":\"CONFIRMADA\"}";
    private static final String REJEITADA = "{\"status\":\"REJEITADA\"}";
    private static final String MOTIVO = "{\"motivo\":\"Parcela já liquidada\"}";

    private static final ResultadoConsulta CONSULTA_RECUSADA =
            new ResultadoConsulta.Falha(RESPOSTA_INESPERADA, "assinatura ausente ou inválida");
    private static final ResultadoRegistro REGISTRO_RECUSADO =
            new ResultadoRegistro.Falha(RESPOSTA_INESPERADA, "assinatura ausente ou inválida");

    static Stream<Arguments> confirmacoesSemAssinaturaValida() {
        return Stream.of(
                Arguments.of("sem assinatura", confirmacao().semAssinatura()),
                Arguments.of("assinada com outra chave", confirmacao().assinadaComOutraChave()),
                Arguments.of("assinatura repetida", confirmacao().comAssinaturaRepetida()),
                Arguments.of("sem correlação", confirmacao().semCorrelacao()),
                Arguments.of("correlação de outra chamada", confirmacao().comCorrelacaoDeOutraChamada()),
                Arguments.of("sem timestamp", confirmacao().semTimestamp()),
                Arguments.of("corpo adulterado", confirmacao().comCorpoAdulteradoDe(REJEITADA)),
                Arguments.of("Retry-After adulterado", confirmacao().comRetryAfterAdulterado("7")));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("confirmacoesSemAssinaturaValida")
    void confirmacaoSemAssinaturaValidaNaoDecide(String caso, RespostaDeTeste resposta) {
        assertThat(consultar(resposta)).isEqualTo(CONSULTA_RECUSADA);
    }

    @Test
    void recusa422SemAssinaturaValidaNaoDecide() {
        assertThat(registrar(RespostaDeTeste.com(422, MOTIVO).semAssinatura())).isEqualTo(REGISTRO_RECUSADO);
        assertThat(registrar(RespostaDeTeste.com(422, MOTIVO).assinadaComOutraChave())).isEqualTo(REGISTRO_RECUSADO);
    }

    @Test
    void pendencia204SemAssinaturaEhRecusada() {
        assertThat(consultar(RespostaDeTeste.semCorpo(204).semAssinatura())).isEqualTo(CONSULTA_RECUSADA);
    }

    @ParameterizedTest
    @ValueSource(longs = {-300, 300})
    void aceitaTimestampNoLimiteDaJanela(long segundos) {
        Duration diferenca = Duration.ofSeconds(segundos);

        assertThat(consultar(confirmacao().comRelogioDiferenteEm(diferenca)))
                .isEqualTo(new ResultadoConsulta.Confirmada());
    }

    @ParameterizedTest
    @ValueSource(longs = {-301, 301})
    void recusaTimestampForaDaJanela(long segundos) {
        Duration diferenca = Duration.ofSeconds(segundos);

        assertThat(consultar(confirmacao().comRelogioDiferenteEm(diferenca))).isEqualTo(CONSULTA_RECUSADA);
    }

    private static RespostaDeTeste confirmacao() {
        return RespostaDeTeste.com(200, CONFIRMADA);
    }
}
