package br.com.portabilidade.dominio.agenda;

import java.util.Objects;
import java.util.Optional;

/** Se a parcela pode entrar em uma portabilidade e, quando não pode, por quê. */
public sealed interface Elegibilidade {

    record Elegivel() implements Elegibilidade {

        @Override
        public Optional<MotivoInelegibilidade> motivoInelegibilidade() {
            return Optional.empty();
        }
    }

    record Inelegivel(MotivoInelegibilidade motivo) implements Elegibilidade {

        public Inelegivel {
            if (Objects.isNull(motivo)) {
                throw new ElegibilidadeInvalidaException("motivo é obrigatório");
            }
        }

        @Override
        public Optional<MotivoInelegibilidade> motivoInelegibilidade() {
            return Optional.of(motivo);
        }
    }

    static Elegibilidade elegivel() {
        return new Elegivel();
    }

    static Elegibilidade inelegivel(MotivoInelegibilidade motivo) {
        return new Inelegivel(motivo);
    }

    /** Vazio se a parcela é elegível. */
    Optional<MotivoInelegibilidade> motivoInelegibilidade();
}
