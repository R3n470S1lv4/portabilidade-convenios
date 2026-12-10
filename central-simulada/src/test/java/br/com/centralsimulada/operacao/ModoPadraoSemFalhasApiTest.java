package br.com.centralsimulada.operacao;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.centralsimulada.SorteioDeTeste;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = {
    "simulador.falhas.indisponibilidade=0",
    "simulador.falhas.atraso=0",
    "simulador.falhas.rejeicao=0"
})
class ModoPadraoSemFalhasApiTest extends TesteDeCenario {

    @Test
    void comProbabilidadesZeradasNuncaFalha() {
        sorteio.fixar(SorteioDeTeste.SEMPRE_FALHA);
        String protocolo = registrarNova("BENEF-001");

        assertPendente(protocolo);
        relogio.avancar(ATRASO_DA_DECISAO);
        assertConfirmada(protocolo);
        assertThat(espera.esperas()).isEmpty();
    }
}
