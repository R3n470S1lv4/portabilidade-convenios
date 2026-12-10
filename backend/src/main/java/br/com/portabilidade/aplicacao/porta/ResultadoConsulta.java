package br.com.portabilidade.aplicacao.porta;

import br.com.portabilidade.dominio.operacao.MotivoRejeicao;
import br.com.portabilidade.dominio.operacao.TipoFalha;
import java.time.Duration;
import java.util.Objects;

public sealed interface ResultadoConsulta {

    /** Sem decisão ainda. A Central pode pedir uma espera antes da próxima consulta; zero se não pediu. */
    record Pendente(Duration espera) implements ResultadoConsulta {

        public Pendente {
            boolean esperaInvalida = Objects.isNull(espera) || espera.isNegative();
            if (esperaInvalida) {
                throw new IllegalArgumentException("espera deve ser zero ou positiva");
            }
        }

        public static Pendente semEspera() {
            return new Pendente(Duration.ZERO);
        }

        public static Pendente comEspera(Duration espera) {
            return new Pendente(espera);
        }
    }

    record Confirmada() implements ResultadoConsulta {
    }

    record Rejeitada(MotivoRejeicao motivo) implements ResultadoConsulta {
    }

    record Falha(TipoFalha tipo, String detalhe) implements ResultadoConsulta {
    }
}
