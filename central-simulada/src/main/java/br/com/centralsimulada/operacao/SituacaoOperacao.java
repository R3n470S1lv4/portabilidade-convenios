package br.com.centralsimulada.operacao;

import java.util.Optional;
import org.apache.commons.lang3.StringUtils;

/** Situação de uma operação. Só a rejeição tem motivo. */
public sealed interface SituacaoOperacao {

    StatusOperacao status();

    default Optional<String> motivoRejeicao() {
        return Optional.empty();
    }

    static SituacaoOperacao pendente() {
        return new Pendente();
    }

    static SituacaoOperacao confirmada() {
        return new Confirmada();
    }

    static SituacaoOperacao rejeitada(String motivo) {
        return new Rejeitada(motivo);
    }

    record Pendente() implements SituacaoOperacao {

        @Override
        public StatusOperacao status() {
            return StatusOperacao.PENDENTE;
        }
    }

    record Confirmada() implements SituacaoOperacao {

        @Override
        public StatusOperacao status() {
            return StatusOperacao.CONFIRMADA;
        }
    }

    record Rejeitada(String motivo) implements SituacaoOperacao {

        public Rejeitada {
            if (StringUtils.isBlank(motivo)) {
                throw new SituacaoOperacaoInvalidaException("a rejeição exige um motivo");
            }
        }

        @Override
        public StatusOperacao status() {
            return StatusOperacao.REJEITADA;
        }

        @Override
        public Optional<String> motivoRejeicao() {
            return Optional.of(motivo);
        }
    }
}
