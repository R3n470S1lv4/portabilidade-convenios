package br.com.portabilidade.aplicacao.porta;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import br.com.portabilidade.aplicacao.porta.ResultadoConsulta.Pendente;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class ResultadoConsultaTest {

    @Test
    void pendenteGuardaAEsperaPedida() {
        assertThat(Pendente.comEspera(Duration.ofSeconds(7)).espera()).hasSeconds(7);
    }

    @Test
    void pendenteSemEsperaTemEsperaZero() {
        assertThat(Pendente.semEspera().espera()).isZero();
    }

    @Test
    void pendenteRecusaEsperaNulaOuNegativa() {
        Duration semDuracao = null;
        Duration negativa = Duration.ofSeconds(-1);

        assertThatExceptionOfType(EsperaInvalidaException.class).isThrownBy(() -> Pendente.comEspera(semDuracao));
        assertThatExceptionOfType(EsperaInvalidaException.class).isThrownBy(() -> Pendente.comEspera(negativa));
    }
}
