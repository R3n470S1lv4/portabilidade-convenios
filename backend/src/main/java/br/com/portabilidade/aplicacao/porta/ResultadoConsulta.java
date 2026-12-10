package br.com.portabilidade.aplicacao.porta;

import br.com.portabilidade.dominio.operacao.MotivoRejeicao;
import br.com.portabilidade.dominio.operacao.TipoFalha;
import java.time.Duration;
import java.util.Optional;

public sealed interface ResultadoConsulta {

    /** Sem decisão ainda. A Central pode pedir uma espera antes da próxima consulta; zero se não pediu. */
    record Pendente(Duration espera) implements ResultadoConsulta {

        public static Pendente semEspera() {
            return new Pendente(Duration.ZERO);
        }

        public static Pendente comEspera(Duration espera) {
            return new Pendente(espera);
        }

        public Optional<Duration> retryAfter() {
            return espera.isZero() ? Optional.empty() : Optional.of(espera);
        }
    }

    record Confirmada() implements ResultadoConsulta {
    }

    record Rejeitada(MotivoRejeicao motivo) implements ResultadoConsulta {
    }

    record Falha(TipoFalha tipo, String detalhe) implements ResultadoConsulta {
    }
}
