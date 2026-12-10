package br.com.portabilidade.dominio.agenda;

import static br.com.portabilidade.dominio.agenda.MotivoInelegibilidade.EM_OPERACAO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import org.junit.jupiter.api.Test;

class ElegibilidadeTest {

    @Test
    void elegivelNaoTemMotivo() {
        assertThat(Elegibilidade.elegivel().motivoInelegibilidade()).isEmpty();
    }

    @Test
    void inelegivelInformaOMotivo() {
        assertThat(Elegibilidade.inelegivel(EM_OPERACAO).motivoInelegibilidade()).contains(EM_OPERACAO);
    }

    @Test
    void inelegivelExigeOMotivo() {
        MotivoInelegibilidade semMotivo = null;

        assertThatExceptionOfType(ElegibilidadeInvalidaException.class)
                .isThrownBy(() -> Elegibilidade.inelegivel(semMotivo));
    }
}
