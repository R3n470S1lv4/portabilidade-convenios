package br.com.portabilidade.dominio.agenda;

import java.util.Optional;

/** Se a parcela pode entrar em uma portabilidade e, quando não pode, por quê. */
public sealed interface Elegibilidade {

    record Elegivel() implements Elegibilidade {
    }

    record Inelegivel(MotivoInelegibilidade motivo) implements Elegibilidade {
    }

    static Elegibilidade elegivel() {
        return new Elegivel();
    }

    static Elegibilidade inelegivel(MotivoInelegibilidade motivo) {
        return new Inelegivel(motivo);
    }

    default Optional<MotivoInelegibilidade> motivoInelegibilidade() {
        if (this instanceof Inelegivel inelegivel) {
            return Optional.of(inelegivel.motivo());
        }
        return Optional.empty();
    }
}
